package com.slotledger.reservation.dto;

import com.slotledger.common.domain.SlotStatus;
import com.slotledger.reservation.domain.Booking;

import java.time.Instant;

public record BookingResponse(
        Long id,
        Long timeSlotId,
        Long resourceId,
        String resourceCode,
        Instant slotStartAt,
        Instant slotEndAt,
        Long userId,
        SlotStatus status,
        String idempotencyKey,
        Instant createdAt,
        Instant updatedAt
) {
    public static BookingResponse from(Booking booking) {
        var slot = booking.getTimeSlot();
        var resource = slot.getResource();
        return new BookingResponse(
                booking.getId(),
                slot.getId(),
                resource.getId(),
                resource.getCode(),
                slot.getStartAt(),
                slot.getEndAt(),
                booking.getUser().getId(),
                booking.getStatus(),
                booking.getIdempotencyKey(),
                booking.getCreatedAt(),
                booking.getUpdatedAt());
    }
}
