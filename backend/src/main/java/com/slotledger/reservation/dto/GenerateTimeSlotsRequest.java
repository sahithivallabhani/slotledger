package com.slotledger.reservation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record GenerateTimeSlotsRequest(
        @NotNull Instant from,
        @NotNull Instant to,
        @Positive @Max(1440) int slotDurationMinutes,
        @Positive Integer capacity
) {
}
