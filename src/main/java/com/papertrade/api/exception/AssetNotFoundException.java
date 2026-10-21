package com.papertrade.api.exception;

public class AssetNotFoundException extends RuntimeException {

    public AssetNotFoundException(Long assetId) {
        super("Asset not found: " + assetId);
    }
}
