package com.slotledger.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record CreateTimeSlotRequest(
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        @Positive Integer capacity
) {
}
