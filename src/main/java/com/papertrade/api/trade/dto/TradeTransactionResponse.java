package com.papertrade.api.trade.dto;

import com.papertrade.api.enums.TradeTransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TradeTransactionResponse(
        UUID transactionId,
        Long userId,
        Long assetId,
        String assetName,
        TradeTransactionType transactionType,
        BigDecimal quantity,
        BigDecimal transactionAmount,
        Instant timestamp) {}
