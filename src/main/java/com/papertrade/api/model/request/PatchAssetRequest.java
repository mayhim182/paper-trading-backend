package com.papertrade.api.model.request;

import com.papertrade.api.enums.AssetStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PatchAssetRequest(
        @Positive
        @Digits(integer = 15, fraction = 4)
        BigDecimal assetPrice,
        
        AssetStatus status
) {

    public boolean hasAnyUpdate() {
        return assetPrice != null || status != null;
    }
}
