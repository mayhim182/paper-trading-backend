package com.papertrade.api.asset.imports.model;

public record AssetImportRawRow(
        int lineNumber,
        String assetIdentifierSymbol,
        String assetName,
        String assetType,
        String assetPrice,
        String status
) {}
