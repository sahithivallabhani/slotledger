package com.slotledger.reservation.dto;

import jakarta.validation.constraints.NotNull;

public record CreateBookingRequest(
        @NotNull Long timeSlotId
) {
}
