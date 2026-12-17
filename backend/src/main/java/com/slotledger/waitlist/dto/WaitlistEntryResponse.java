package com.slotledger.waitlist.dto;

import com.slotledger.common.domain.SlotStatus;
import com.slotledger.waitlist.domain.WaitlistEntry;

import java.math.BigDecimal;
import java.time.Instant;

public record WaitlistEntryResponse(
        Long id,
        Long timeSlotId,
        Long resourceId,
        String resourceCode,
        Instant slotStartAt,
        Instant slotEndAt,
        Long userId,
        SlotStatus status,
        BigDecimal fairnessScore,
        Integer position,
        Instant promotedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static WaitlistEntryResponse from(WaitlistEntry entry, Integer position) {
        var slot = entry.getTimeSlot();
        var resource = slot.getResource();
        return new WaitlistEntryResponse(
                entry.getId(),
                slot.getId(),
                resource.getId(),
                resource.getCode(),
                slot.getStartAt(),
                slot.getEndAt(),
                entry.getUser().getId(),
                entry.getStatus(),
                entry.getFairnessScore(),
                position,
                entry.getPromotedAt(),
                entry.getCreatedAt(),
                entry.getUpdatedAt());
    }
}
