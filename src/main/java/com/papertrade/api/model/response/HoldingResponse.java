package com.papertrade.api.model.response;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * {@code currentPrice}, {@code currentValue}, {@code unrealisedPnl} and {@code priceAsOf} are null when the asset
 * has no price yet. {@code priceAsOf} is when that price was last updated; values are not real-time.
 */
public record HoldingResponse(
        Long userId,
        Long assetId,
        String assetName,
        BigDecimal quantity,
        BigDecimal purchaseAmount,
        BigDecimal averageUnitPrice,
        Instant updatedAt,
        BigDecimal currentPrice,
        BigDecimal currentValue,
        BigDecimal unrealisedPnl,
        Instant priceAsOf) {}
