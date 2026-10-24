package com.papertrade.api.model.response;

import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.UserStatus;
import java.time.Instant;
import java.time.LocalDate;

public record RegisterUserResponse(
        Long userId,
        String username,
        Role role,
        Long onboardedBy,
        Instant onboardingDate,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String contactNumber,
        String email,
        UserStatus status) {}
