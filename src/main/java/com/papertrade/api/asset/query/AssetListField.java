package com.papertrade.api.asset.query;

import com.papertrade.api.enums.AssetListValueType;
import com.papertrade.api.enums.FilterOperator;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum AssetListField {
    ASSET_IDENTIFIER_SYMBOL(
            "assetIdentifierSymbol",
            "assetIdentifierSymbol",
            AssetListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    ASSET_NAME(
            "assetName",
            "assetName",
            AssetListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    ASSET_TYPE(
            "assetType",
            "assetType",
            AssetListValueType.ASSET_TYPE,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    ASSET_PRICE(
            "assetPrice",
            "assetPrice",
            AssetListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    STATUS(
            "status",
            "assetStatus",
            AssetListValueType.ASSET_STATUS,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true);

    private final String apiName;
    private final String attributeName;
    private final AssetListValueType valueType;
    private final Set<FilterOperator> allowedOperators;
    private final boolean sortable;

    AssetListField(
            String apiName,
            String attributeName,
            AssetListValueType valueType,
            Set<FilterOperator> allowedOperators,
            boolean sortable) {
        this.apiName = apiName;
        this.attributeName = attributeName;
        this.valueType = valueType;
        this.allowedOperators = allowedOperators;
        this.sortable = sortable;
    }

    public String apiName() {
        return apiName;
    }

    public String attributeName() {
        return attributeName;
    }

    public AssetListValueType valueType() {
        return valueType;
    }

    public Set<FilterOperator> allowedOperators() {
        return allowedOperators;
    }

    public boolean sortable() {
        return sortable;
    }

    public static Optional<AssetListField> fromApiName(String apiName) {
        return Arrays.stream(values())
                .filter(field -> field.apiName.equals(apiName))
                .findFirst();
    }
}
