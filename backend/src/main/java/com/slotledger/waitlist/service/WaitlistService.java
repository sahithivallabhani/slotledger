package com.slotledger.waitlist.service;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.fairness.domain.AuditLog;
import com.slotledger.fairness.repository.AuditLogRepository;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import com.slotledger.waitlist.domain.WaitlistEntry;
import com.slotledger.waitlist.dto.JoinWaitlistRequest;
import com.slotledger.waitlist.dto.WaitlistEntryResponse;
import com.slotledger.waitlist.repository.WaitlistEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class WaitlistService {

    private static final Logger log = LoggerFactory.getLogger(WaitlistService.class);

    private final WaitlistEntryRepository waitlistEntryRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public WaitlistService(
            WaitlistEntryRepository waitlistEntryRepository,
            TimeSlotRepository timeSlotRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository) {
        this.waitlistEntryRepository = waitlistEntryRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public WaitlistEntryResponse join(JwtService.JwtPrincipal principal, JoinWaitlistRequest request) {
        Long userId = principal.userId();
        Long slotId = request.timeSlotId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new SlotLedgerException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));

        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND, "TIME_SLOT_NOT_FOUND", "Time slot not found: " + slotId));

        if (!slot.getResource().isActive()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT, "RESOURCE_INACTIVE", "Cannot join waitlist for an inactive resource");
        }

        if (!slot.getEndAt().isAfter(Instant.now())) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT, "SLOT_EXPIRED", "Cannot join waitlist for an expired time slot");
        }

        if (slot.getBookedCount() < slot.getCapacity()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "SLOT_HAS_CAPACITY",
                    "Time slot still has available capacity; book directly");
        }

        if (bookingRepository.existsByTimeSlotIdAndUserIdAndStatus(slotId, userId, SlotStatus.BOOKED)) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT, "ALREADY_BOOKED", "User already has an active booking for this time slot");
        }

        if (waitlistEntryRepository.existsByTimeSlotIdAndUserIdAndStatus(slotId, userId, SlotStatus.WAITLISTED)) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT, "ALREADY_WAITLISTED", "User is already on the waitlist for this time slot");
        }

        WaitlistEntry saved = waitlistEntryRepository.save(
                new WaitlistEntry(slot, user, SlotStatus.WAITLISTED, BigDecimal.ZERO));

        int position = computePosition(slotId, saved.getId());
        auditLogRepository.save(new AuditLog(
                user, "WaitlistEntry", saved.getId(), "WAITLISTED",
                MDC.get(RequestIdFilter.MDC_KEY), "Joined waitlist for timeSlotId=" + slotId));
        log.info("User id={} joined waitlist id={} timeSlotId={} position={}",
                userId, saved.getId(), slotId, position);

        return WaitlistEntryResponse.from(saved, position);
    }

    @Transactional(readOnly = true)
    public Page<WaitlistEntryResponse> listMine(
            JwtService.JwtPrincipal principal,
            SlotStatus status,
            Pageable pageable) {
        Page<WaitlistEntry> page = status == null
                ? waitlistEntryRepository.findByUserId(principal.userId(), pageable)
                : waitlistEntryRepository.findByUserIdAndStatus(principal.userId(), status, pageable);

        return page.map(entry -> {
            Integer position = entry.getStatus() == SlotStatus.WAITLISTED
                    ? computePosition(entry.getTimeSlot().getId(), entry.getId())
                    : null;
            return WaitlistEntryResponse.from(entry, position);
        });
    }

    @Transactional
    public WaitlistEntryResponse cancel(Long id, JwtService.JwtPrincipal principal) {
        WaitlistEntry entry = waitlistEntryRepository.findById(id)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND, "WAITLIST_NOT_FOUND", "Waitlist entry not found: " + id));

        boolean isOwner = entry.getUser().getId().equals(principal.userId());
        boolean isPrivileged = principal.role() == UserRole.ADMIN || principal.role() == UserRole.MANAGER;
        if (!isOwner && !isPrivileged) {
            throw new SlotLedgerException(
                    HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to cancel this waitlist entry");
        }

        if (entry.getStatus() == SlotStatus.CANCELLED) {
            return WaitlistEntryResponse.from(entry, null);
        }

        if (entry.getStatus() != SlotStatus.WAITLISTED) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "WAITLIST_NOT_CANCELLABLE",
                    "Waitlist entry cannot be cancelled in status: " + entry.getStatus());
        }

        entry.setStatus(SlotStatus.CANCELLED);
        WaitlistEntry saved = waitlistEntryRepository.save(entry);

        User actor = userRepository.findById(principal.userId()).orElse(null);
        auditLogRepository.save(new AuditLog(
                actor, "WaitlistEntry", saved.getId(), "CANCELLED",
                MDC.get(RequestIdFilter.MDC_KEY), "Cancelled waitlist entry id=" + id));
        log.info("Cancelled waitlist entry id={} by userId={}", id, principal.userId());

        return WaitlistEntryResponse.from(saved, null);
    }

    private int computePosition(Long slotId, Long entryId) {
        List<WaitlistEntry> queue = waitlistEntryRepository
                .findByTimeSlotIdAndStatusOrderByFairnessScoreDescCreatedAtAsc(slotId, SlotStatus.WAITLISTED);
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).getId().equals(entryId)) {
                return i + 1;
            }
        }
        return queue.size();
    }
}
