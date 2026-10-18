package com.papertrade.api.asset.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record AssetSyncRequest(@NotEmpty List<String> assetNames) {}
