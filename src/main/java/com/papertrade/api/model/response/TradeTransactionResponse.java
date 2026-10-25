package com.papertrade.api.model.response;

import com.papertrade.api.enums.TradeTransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TradeTransactionResponse(
        UUID transactionId,
        Long userId,
        String username,
        Long assetId,
        String assetName,
        TradeTransactionType transactionType,
        BigDecimal quantity,
        BigDecimal transactionAmount,
        Instant timestamp) {}
