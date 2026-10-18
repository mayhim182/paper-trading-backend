package com.papertrade.api.holding.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record HoldingResponse(
        Long userId,
        Long assetId,
        String assetName,
        BigDecimal quantity,
        BigDecimal purchaseAmount,
        Instant updatedAt) {}
