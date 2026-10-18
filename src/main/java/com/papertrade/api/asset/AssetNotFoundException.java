package com.papertrade.api.asset;

public class AssetNotFoundException extends RuntimeException {

    public AssetNotFoundException(Long assetId) {
        super("Asset not found: " + assetId);
    }
}
