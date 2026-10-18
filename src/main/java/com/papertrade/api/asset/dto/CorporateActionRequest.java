package com.papertrade.api.asset.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CorporateActionRequest(
        @NotNull Long assetId,
        @NotNull @DecimalMin("0.000001") BigDecimal ratioNumerator,
        @NotNull @DecimalMin("0.000001") BigDecimal ratioDenominator) {}
