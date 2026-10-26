package com.papertrade.api.model.response;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;

public record AssetResponse(
        Long assetId,
        String assetIdentifierSymbol,
        String assetName,
        AssetType assetType,
        AssetStatus status
) {}
