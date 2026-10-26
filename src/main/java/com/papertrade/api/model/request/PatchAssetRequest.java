package com.papertrade.api.model.request;

import com.papertrade.api.enums.AssetStatus;

public record PatchAssetRequest(AssetStatus status) {

    public boolean hasAnyUpdate() {
        return status != null;
    }
}
