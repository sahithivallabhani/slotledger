package com.slotledger.reservation.service;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.common.redis.SlotAvailabilityCacheService;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.fairness.domain.AuditLog;
import com.slotledger.fairness.repository.AuditLogRepository;
import com.slotledger.reservation.domain.Booking;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import com.slotledger.waitlist.domain.WaitlistEntry;
import com.slotledger.waitlist.repository.WaitlistEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Executes single-attempt transactional booking and cancellation units of work
 * so {@link BookingService} can safely retry on optimistic locking conflicts.
 */
@Service
public class BookingTxService {

    private static final Logger log = LoggerFactory.getLogger(BookingTxService.class);

    private final BookingRepository bookingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final WaitlistEntryRepository waitlistEntryRepository;
    private final SlotAvailabilityCacheService slotAvailabilityCacheService;

    public BookingTxService(
            BookingRepository bookingRepository,
            TimeSlotRepository timeSlotRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            WaitlistEntryRepository waitlistEntryRepository,
            SlotAvailabilityCacheService slotAvailabilityCacheService) {
        this.bookingRepository = bookingRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.waitlistEntryRepository = waitlistEntryRepository;
        this.slotAvailabilityCacheService = slotAvailabilityCacheService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BookingResponse tryCreateBooking(Long userId, Long timeSlotId, String idempotencyKey) {
        if (idempotencyKey != null) {
            var existing = bookingRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                Booking found = existing.get();
                if (!found.getUser().getId().equals(userId)
                        || !found.getTimeSlot().getId().equals(timeSlotId)) {
                    throw new SlotLedgerException(
                            HttpStatus.CONFLICT,
                            "IDEMPOTENCY_CONFLICT",
                            "Idempotency-Key was already used with a different booking payload");
                }
                return BookingResponse.from(found);
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "User not found: " + userId));

        TimeSlot slot = timeSlotRepository.findById(timeSlotId)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "TIME_SLOT_NOT_FOUND",
                        "Time slot not found: " + timeSlotId));

        if (!slot.getResource().isActive()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "RESOURCE_INACTIVE",
                    "Cannot book an inactive resource");
        }

        if (!slot.getEndAt().isAfter(Instant.now())) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "SLOT_EXPIRED",
                    "Cannot book a time slot that has already ended");
        }

        if (bookingRepository.existsByTimeSlotIdAndUserIdAndStatus(timeSlotId, userId, SlotStatus.BOOKED)) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "ALREADY_BOOKED",
                    "User already has an active booking for this time slot");
        }

        if (slot.getBookedCount() >= slot.getCapacity()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "SLOT_FULL",
                    "Time slot is at full capacity");
        }

        slot.setBookedCount(slot.getBookedCount() + 1);
        timeSlotRepository.saveAndFlush(slot);

        Booking saved = bookingRepository.save(new Booking(slot, user, SlotStatus.BOOKED, idempotencyKey));
        slotAvailabilityCacheService.evict(timeSlotId);
        writeAudit(user, "Booking", saved.getId(), "BOOKED", "Booked timeSlotId=" + timeSlotId);
        log.info("Created booking id={} timeSlotId={} userId={}", saved.getId(), timeSlotId, userId);

        return BookingResponse.from(saved);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BookingResponse tryCancelBooking(Long bookingId, JwtService.JwtPrincipal principal) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "BOOKING_NOT_FOUND",
                        "Booking not found: " + bookingId));

        boolean isOwner = booking.getUser().getId().equals(principal.userId());
        boolean isPrivileged = principal.role() == UserRole.ADMIN || principal.role() == UserRole.MANAGER;
        if (!isOwner && !isPrivileged) {
            throw new SlotLedgerException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "You do not have permission to cancel this booking");
        }

        if (booking.getStatus() == SlotStatus.CANCELLED) {
            return BookingResponse.from(booking);
        }

        if (booking.getStatus() != SlotStatus.BOOKED && booking.getStatus() != SlotStatus.PROMOTED) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "BOOKING_NOT_CANCELLABLE",
                    "Booking cannot be cancelled in status: " + booking.getStatus());
        }

        TimeSlot slot = booking.getTimeSlot();
        slot.setBookedCount(Math.max(0, slot.getBookedCount() - 1));
        timeSlotRepository.saveAndFlush(slot);

        booking.setStatus(SlotStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        User actor = userRepository.findById(principal.userId()).orElse(null);
        writeAudit(actor, "Booking", saved.getId(), "CANCELLED", "Cancelled bookingId=" + bookingId);
        log.info("Cancelled booking id={} by userId={}", bookingId, principal.userId());

        promoteNextWaitlistedUser(slot, actor);
        slotAvailabilityCacheService.evict(slot.getId());

        return BookingResponse.from(saved);
    }

    private void promoteNextWaitlistedUser(TimeSlot slot, User actor) {
        if (slot.getBookedCount() >= slot.getCapacity()) {
            return;
        }
        var queue = waitlistEntryRepository
                .findByTimeSlotIdAndStatusOrderByFairnessScoreDescCreatedAtAsc(slot.getId(), SlotStatus.WAITLISTED);
        if (queue.isEmpty()) {
            return;
        }

        WaitlistEntry next = queue.getFirst();
        next.setStatus(SlotStatus.PROMOTED);
        next.setPromotedAt(Instant.now());
        waitlistEntryRepository.save(next);

        slot.setBookedCount(slot.getBookedCount() + 1);
        timeSlotRepository.saveAndFlush(slot);

        Booking promotedBooking = bookingRepository.save(new Booking(slot, next.getUser(), SlotStatus.BOOKED, null));
        writeAudit(actor, "WaitlistEntry", next.getId(), "PROMOTED",
                "Promoted waitlistEntryId=" + next.getId() + " to bookingId=" + promotedBooking.getId());
        writeAudit(next.getUser(), "Booking", promotedBooking.getId(), "BOOKED",
                "Auto-booked via waitlist promotion for timeSlotId=" + slot.getId());
        log.info("Promoted waitlistEntryId={} to bookingId={} for timeSlotId={}",
                next.getId(), promotedBooking.getId(), slot.getId());
    }

    private void writeAudit(User actor, String entityType, Long entityId, String action, String details) {
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        auditLogRepository.save(new AuditLog(actor, entityType, entityId, action, requestId, details));
    }
}
