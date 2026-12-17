package com.slotledger.waitlist.dto;

import jakarta.validation.constraints.NotNull;

public record JoinWaitlistRequest(
        @NotNull Long timeSlotId
) {
}
