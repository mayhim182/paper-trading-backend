package com.papertrade.api.model.response;

import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.UserStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record UserResponse(
        Long userId,
        String username,
        Role role,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        LocalDate dob,
        Instant createdAt,
        Long createdBy,
        UserStatus status,
        BrokerageType brokerageType,
        BigDecimal brokerageValue) {}
