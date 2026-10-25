package com.papertrade.api.model.response;

import com.papertrade.api.enums.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID transactionId,
        Long userId,
        String username,
        Long assetId,
        String assetName,
        TransactionType transactionType,
        BigDecimal quantity,
        BigDecimal transactionAmount,
        BigDecimal realisedPnl,
        Instant timestamp) {}
