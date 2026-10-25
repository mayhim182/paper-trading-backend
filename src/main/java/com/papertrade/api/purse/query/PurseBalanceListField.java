package com.papertrade.api.purse.query;

import com.papertrade.api.enums.FilterOperator;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum PurseBalanceListField {
    USER_ID(
            "userId",
            PurseBalanceEntityPart.USER,
            "userId",
            PurseBalanceListValueType.LONG,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    USERNAME(
            "username",
            PurseBalanceEntityPart.USER,
            "username",
            PurseBalanceListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    FIRST_NAME(
            "firstName",
            PurseBalanceEntityPart.PROFILE,
            "firstName",
            PurseBalanceListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    LAST_NAME(
            "lastName",
            PurseBalanceEntityPart.PROFILE,
            "lastName",
            PurseBalanceListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    STATUS(
            "status",
            PurseBalanceEntityPart.PROFILE,
            "status",
            PurseBalanceListValueType.USER_STATUS,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    CURRENT_BALANCE(
            "currentBalance",
            PurseBalanceEntityPart.COMPUTED,
            null,
            PurseBalanceListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    BALANCE_AS_OF(
            "balanceAsOf",
            PurseBalanceEntityPart.COMPUTED,
            null,
            PurseBalanceListValueType.INSTANT,
            Set.of(FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true);

    private final String apiName;
    private final PurseBalanceEntityPart entityPart;
    private final String attributeName;
    private final PurseBalanceListValueType valueType;
    private final Set<FilterOperator> allowedOperators;
    private final boolean sortable;

    PurseBalanceListField(
            String apiName,
            PurseBalanceEntityPart entityPart,
            String attributeName,
            PurseBalanceListValueType valueType,
            Set<FilterOperator> allowedOperators,
            boolean sortable) {
        this.apiName = apiName;
        this.entityPart = entityPart;
        this.attributeName = attributeName;
        this.valueType = valueType;
        this.allowedOperators = allowedOperators;
        this.sortable = sortable;
    }

    public String apiName() {
        return apiName;
    }

    public PurseBalanceEntityPart entityPart() {
        return entityPart;
    }

    public String attributeName() {
        return attributeName;
    }

    public PurseBalanceListValueType valueType() {
        return valueType;
    }

    public Set<FilterOperator> allowedOperators() {
        return allowedOperators;
    }

    public boolean sortable() {
        return sortable;
    }

    public static Optional<PurseBalanceListField> fromApiName(String apiName) {
        return Arrays.stream(values())
                .filter(field -> field.apiName.equals(apiName))
                .findFirst();
    }
}
