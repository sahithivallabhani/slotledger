package com.slotledger.reservation.controller;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.dto.CreateBookingRequest;
import com.slotledger.reservation.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(
            @AuthenticationPrincipal JwtService.JwtPrincipal principal,
            @Valid @RequestBody CreateBookingRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return bookingService.create(principal, request, idempotencyKey);
    }

    @GetMapping("/me")
    public Page<BookingResponse> listMine(
            @AuthenticationPrincipal JwtService.JwtPrincipal principal,
            @RequestParam(required = false) SlotStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return bookingService.listMine(principal, status, pageable);
    }

    @GetMapping("/{id}")
    public BookingResponse getById(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtService.JwtPrincipal principal) {
        return bookingService.getById(id, principal);
    }

    @DeleteMapping("/{id}")
    public BookingResponse cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtService.JwtPrincipal principal) {
        return bookingService.cancel(id, principal);
    }
}
