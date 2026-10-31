package com.papertrade.api.model.response;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import java.math.BigDecimal;
import java.time.Instant;

public record AssetResponse(
        Long assetId,
        String assetIdentifierSymbol,
        String assetName,
        AssetType assetType,
        AssetStatus status,
        BigDecimal assetPrice,
        Instant priceUpdatedAt
) {}
