package com.slotledger.resource.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateResourceRequest(
        @Size(min = 1, max = 150) String name,
        @Size(max = 500) String description,
        @Positive Integer defaultCapacity,
        Boolean active
) {
}
