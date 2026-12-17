package com.slotledger.auth.dto;

import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;

public record UserSummaryResponse(
        Long id,
        String email,
        String fullName,
        UserRole role
) {
    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
