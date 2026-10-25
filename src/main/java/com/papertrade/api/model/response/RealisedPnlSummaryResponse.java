package com.papertrade.api.model.response;

import java.math.BigDecimal;

public record RealisedPnlSummaryResponse(
        Long userId,
        BigDecimal todayRealisedPnl,
        BigDecimal last7DaysRealisedPnl,
        BigDecimal last30DaysRealisedPnl,
        BigDecimal last1YearRealisedPnl
) {}
