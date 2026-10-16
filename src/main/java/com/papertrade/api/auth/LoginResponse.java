package com.papertrade.api.auth;

import com.papertrade.api.domain.Role;

public record LoginResponse(
        Long userId,
        String username,
        Role role,
        String accessToken,
        String tokenType,
        long expiresIn) {
}