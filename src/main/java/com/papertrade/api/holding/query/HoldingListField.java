package com.papertrade.api.holding.query;

import com.papertrade.api.enums.FilterOperator;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum HoldingListField {
    ASSET_ID(
            "assetId",
            HoldingListValueType.LONG,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    ASSET_NAME(
            "assetName",
            HoldingListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    QUANTITY(
            "quantity",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    PURCHASE_AMOUNT(
            "purchaseAmount",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    AVERAGE_UNIT_PRICE(
            "averageUnitPrice",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    UPDATED_AT(
            "updatedAt",
            HoldingListValueType.INSTANT,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    CURRENT_PRICE(
            "currentPrice",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    CURRENT_VALUE(
            "currentValue",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    UNREALISED_PNL(
            "unrealisedPnl",
            HoldingListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    PRICE_AS_OF(
            "priceAsOf",
            HoldingListValueType.INSTANT,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true);

    private final String apiName;
    private final HoldingListValueType valueType;
    private final Set<FilterOperator> allowedOperators;
    private final boolean sortable;

    HoldingListField(
            String apiName,
            HoldingListValueType valueType,
            Set<FilterOperator> allowedOperators,
            boolean sortable) {
        this.apiName = apiName;
        this.valueType = valueType;
        this.allowedOperators = allowedOperators;
        this.sortable = sortable;
    }

    public String apiName() {
        return apiName;
    }

    public HoldingListValueType valueType() {
        return valueType;
    }

    public Set<FilterOperator> allowedOperators() {
        return allowedOperators;
    }

    public boolean sortable() {
        return sortable;
    }

    public static Optional<HoldingListField> fromApiName(String apiName) {
        return Arrays.stream(values()).filter(field -> field.apiName.equals(apiName)).findFirst();
    }
}
