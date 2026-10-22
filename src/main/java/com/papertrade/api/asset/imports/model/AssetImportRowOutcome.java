package com.papertrade.api.asset.imports.model;

public record AssetImportRowOutcome(
        int lineNumber,
        String assetIdentifierSymbol,
        String assetName,
        String assetType,
        String assetPrice,
        String status,
        RowStatus rowStatus,
        Long assetId,
        String error
) {

    public enum RowStatus {
        CREATED,
        UPDATED,
        FAILED
    }
}
