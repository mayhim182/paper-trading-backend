package com.papertrade.api.user.dto;

import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.UserStatus;

public record UserListItemResponse(
        Long userId,
        String username,
        Role role,
        UserStatus status) {}
