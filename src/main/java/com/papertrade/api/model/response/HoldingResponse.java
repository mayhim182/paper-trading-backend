package com.papertrade.api.model.response;

import java.math.BigDecimal;
import java.time.Instant;

public record HoldingResponse(
        Long userId,
        Long assetId,
        String assetName,
        BigDecimal quantity,
        BigDecimal purchaseAmount,
        BigDecimal averageUnitPrice,
        Instant updatedAt) {}
