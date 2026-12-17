package com.slotledger.reservation.dto;

import com.slotledger.reservation.domain.TimeSlot;

import java.time.Instant;

public record TimeSlotResponse(
        Long id,
        Long resourceId,
        String resourceCode,
        Instant startAt,
        Instant endAt,
        int capacity,
        int bookedCount,
        int availableSpots
) {
    public static TimeSlotResponse from(TimeSlot slot) {
        int available = Math.max(0, slot.getCapacity() - slot.getBookedCount());
        return new TimeSlotResponse(
                slot.getId(),
                slot.getResource().getId(),
                slot.getResource().getCode(),
                slot.getStartAt(),
                slot.getEndAt(),
                slot.getCapacity(),
                slot.getBookedCount(),
                available);
    }
}
