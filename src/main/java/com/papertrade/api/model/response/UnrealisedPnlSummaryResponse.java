package com.papertrade.api.model.response;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Consolidated unrealised P&amp;L over the holdings whose asset has a price. Holdings without a price are only counted
 * in {@code unpricedHoldingCount}. The amounts are null when every holding is unpriced. {@code priceAsOf} is the
 * oldest price timestamp among the priced holdings, i.e. the figures are at least that stale.
 */
public record UnrealisedPnlSummaryResponse(
        BigDecimal investedAmount,
        BigDecimal currentValue,
        BigDecimal unrealisedPnl,
        Instant priceAsOf,
        int pricedHoldingCount,
        int unpricedHoldingCount) {}
