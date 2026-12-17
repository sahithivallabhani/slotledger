package com.slotledger.resource.dto;

import com.slotledger.resource.domain.Resource;

import java.time.Instant;

public record ResourceResponse(
        Long id,
        String code,
        String name,
        String description,
        int defaultCapacity,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static ResourceResponse from(Resource resource) {
        return new ResourceResponse(
                resource.getId(),
                resource.getCode(),
                resource.getName(),
                resource.getDescription(),
                resource.getDefaultCapacity(),
                resource.isActive(),
                resource.getCreatedAt(),
                resource.getUpdatedAt());
    }
}
