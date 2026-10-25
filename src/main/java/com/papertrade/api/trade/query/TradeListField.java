package com.papertrade.api.trade.query;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.enums.TradeListValueType;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum TradeListField {
    USER_ID(
            "userId",
            "userId",
            TradeListValueType.LONG,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    ASSET_ID(
            "assetId",
            "assetId",
            TradeListValueType.LONG,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    TRANSACTION_TYPE(
            "transactionType",
            "transactionType",
            TradeListValueType.TRANSACTION_TYPE,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    QUANTITY(
            "quantity",
            "quantity",
            TradeListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    TRANSACTION_AMOUNT(
            "transactionAmount",
            "transactionAmount",
            TradeListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    TIMESTAMP(
            "timestamp",
            "timestamp",
            TradeListValueType.INSTANT,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    USERNAME(
            "username",
            "username",
            TradeListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            false),
    ASSET_NAME(
            "assetName",
            "assetName",
            TradeListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            false);

    private final String apiName;
    private final String attributeName;
    private final TradeListValueType valueType;
    private final Set<FilterOperator> allowedOperators;
    private final boolean sortable;

    TradeListField(
            String apiName,
            String attributeName,
            TradeListValueType valueType,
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

    public TradeListValueType valueType() {
        return valueType;
    }

    public Set<FilterOperator> allowedOperators() {
        return allowedOperators;
    }

    public boolean sortable() {
        return sortable;
    }

    public static Optional<TradeListField> fromApiName(String apiName) {
        return Arrays.stream(values()).filter(field -> field.apiName.equals(apiName)).findFirst();
    }
}
