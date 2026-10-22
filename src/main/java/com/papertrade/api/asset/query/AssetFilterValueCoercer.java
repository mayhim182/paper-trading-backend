package com.papertrade.api.asset.query;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

final class AssetFilterValueCoercer {

    private AssetFilterValueCoercer() {}

    static String asString(AssetListFilter filter) {
        return filter.value().trim();
    }

    static BigDecimal asBigDecimal(AssetListFilter filter) {
        try {
            return new BigDecimal(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw new InvalidAssetListQueryException("Invalid numeric value for field " + filter.field().apiName() + ": " + filter.value());
        }
    }

    static AssetType asAssetType(AssetListFilter filter) {
        String raw = filter.value().trim();
        try {
            return AssetType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidAssetListQueryException("Invalid asset type value for field " + filter.field().apiName() + ": " + raw);
        }
    }

    static List<AssetType> asAssetTypeList(AssetListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> {
                    try {
                        return AssetType.valueOf(value.toUpperCase());
                    } catch (IllegalArgumentException ex) {
                        throw new InvalidAssetListQueryException("Invalid asset type value for field " + filter.field().apiName() + ": " + value);
                    }
                })
                .toList();
    }

    static AssetStatus asAssetStatus(AssetListFilter filter) {
        String raw = filter.value().trim();
        try {
            return AssetStatus.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidAssetListQueryException("Invalid status value for field " + filter.field().apiName() + ": " + raw);
        }
    }

    static List<AssetStatus> asAssetStatusList(AssetListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> {
                    try {
                        return AssetStatus.valueOf(value.toUpperCase());
                    } catch (IllegalArgumentException ex) {
                        throw new InvalidAssetListQueryException("Invalid status value for field " + filter.field().apiName() + ": " + value);
                    }
                })
                .toList();
    }
}
