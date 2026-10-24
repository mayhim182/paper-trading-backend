package com.papertrade.api.model.request;

import com.papertrade.api.enums.TradeTransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record SubmitTradeRequest(
        @NotNull Long assetId,
        @NotNull TradeTransactionType side,
        @NotNull @DecimalMin("0.000001") BigDecimal quantity,
        @NotNull @DecimalMin("0.01") BigDecimal transactionAmount,
        Instant timestamp) {}
