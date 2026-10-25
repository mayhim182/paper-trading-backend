package com.papertrade.api.model.response;

import com.papertrade.api.enums.UserStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PurseBalanceListItemResponse(
        Long userId,
        String username,
        String firstName,
        String lastName,
        UserStatus status,
        BigDecimal currentBalance,
        Instant balanceAsOf
) {}
