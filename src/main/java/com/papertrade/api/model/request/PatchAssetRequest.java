package com.papertrade.api.model.request;

import com.papertrade.api.enums.AssetStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PatchAssetRequest(
        AssetStatus status,

        @Positive
        @Digits(integer = 15, fraction = 4)
        BigDecimal assetPrice
) {

    public boolean hasAnyUpdate() {
        return status != null || assetPrice != null;
    }
}
