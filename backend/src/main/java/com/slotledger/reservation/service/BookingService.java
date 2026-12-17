package com.slotledger.reservation.service;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.reservation.domain.Booking;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.dto.CreateBookingRequest;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.user.domain.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final int MAX_OPTIMISTIC_LOCK_RETRIES = 3;

    private final BookingTxService bookingTxService;
    private final BookingRepository bookingRepository;

    public BookingService(BookingTxService bookingTxService, BookingRepository bookingRepository) {
        this.bookingTxService = bookingTxService;
        this.bookingRepository = bookingRepository;
    }

    public BookingResponse create(JwtService.JwtPrincipal principal, CreateBookingRequest request, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        for (int attempt = 1; attempt <= MAX_OPTIMISTIC_LOCK_RETRIES; attempt++) {
            try {
                return bookingTxService.tryCreateBooking(principal.userId(), request.timeSlotId(), normalizedKey);
            } catch (ObjectOptimisticLockingFailureException ex) {
                log.warn("Optimistic lock conflict on createBooking attempt={}/{} timeSlotId={}",
                        attempt, MAX_OPTIMISTIC_LOCK_RETRIES, request.timeSlotId());
                if (attempt == MAX_OPTIMISTIC_LOCK_RETRIES) {
                    throw new SlotLedgerException(
                            HttpStatus.CONFLICT,
                            "CONCURRENT_MODIFICATION",
                            "The time slot was modified concurrently; please retry");
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> listMine(JwtService.JwtPrincipal principal, SlotStatus status, Pageable pageable) {
        Page<Booking> page = status == null
                ? bookingRepository.findByUserId(principal.userId(), pageable)
                : bookingRepository.findByUserIdAndStatus(principal.userId(), status, pageable);
        return page.map(BookingResponse::from);
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(Long id, JwtService.JwtPrincipal principal) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "BOOKING_NOT_FOUND",
                        "Booking not found: " + id));

        boolean isOwner = booking.getUser().getId().equals(principal.userId());
        boolean isPrivileged = principal.role() == UserRole.ADMIN || principal.role() == UserRole.MANAGER;
        if (!isOwner && !isPrivileged) {
            throw new SlotLedgerException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "You do not have permission to view this booking");
        }
        return BookingResponse.from(booking);
    }

    public BookingResponse cancel(Long id, JwtService.JwtPrincipal principal) {
        for (int attempt = 1; attempt <= MAX_OPTIMISTIC_LOCK_RETRIES; attempt++) {
            try {
                return bookingTxService.tryCancelBooking(id, principal);
            } catch (ObjectOptimisticLockingFailureException ex) {
                log.warn("Optimistic lock conflict on cancelBooking attempt={}/{} bookingId={}",
                        attempt, MAX_OPTIMISTIC_LOCK_RETRIES, id);
                if (attempt == MAX_OPTIMISTIC_LOCK_RETRIES) {
                    throw new SlotLedgerException(
                            HttpStatus.CONFLICT,
                            "CONCURRENT_MODIFICATION",
                            "The time slot was modified concurrently; please retry");
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        String trimmed = idempotencyKey.trim();
        if (trimmed.length() > 100) {
            throw new SlotLedgerException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key must be at most 100 characters");
        }
        return trimmed;
    }
}
