package com.papertrade.api.exception;

public class DuplicateAssetIdentifierException extends RuntimeException {

    public DuplicateAssetIdentifierException(String assetIdentifierSymbol) {
        super("Asset identifier already exists: " + assetIdentifierSymbol);
    }
}
