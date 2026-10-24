package com.papertrade.api.model.response;

import com.papertrade.api.enums.Role;

public record LoginResponse(
        Long userId,
        String username,
        Role role,
        String accessToken,
        String tokenType,
        long expiresIn) {
}