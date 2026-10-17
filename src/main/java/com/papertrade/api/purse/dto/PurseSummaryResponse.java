package com.papertrade.api.purse.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PurseSummaryResponse(
        Long userId,
        String username,
        BigDecimal currentBalance,
        Instant asOf,
        int transactionCount) {}
