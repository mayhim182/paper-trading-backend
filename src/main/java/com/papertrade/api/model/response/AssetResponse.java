package com.papertrade.api.model.response;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import java.math.BigDecimal;

public record AssetResponse(
        Long assetId,
        String assetIdentifierSymbol,
        String assetName,
        AssetType assetType,
        BigDecimal assetPrice,
        AssetStatus status
) {}
