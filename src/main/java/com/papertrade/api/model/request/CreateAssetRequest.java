package com.papertrade.api.model.request;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAssetRequest(
        @NotBlank
        @Size(max = 64)
        String assetIdentifierSymbol,

        @NotBlank
        @Size(max = 255)
        String assetName,

        @NotNull AssetType assetType,

        AssetStatus status
) {}
