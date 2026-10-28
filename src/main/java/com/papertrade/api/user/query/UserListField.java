package com.papertrade.api.user.query;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.enums.UserListValueType;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum UserListField {
    FIRST_NAME(
            "firstName",
            UserEntityPart.PROFILE,
            "firstName",
            UserListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    LAST_NAME(
            "lastName",
            UserEntityPart.PROFILE,
            "lastName",
            UserListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    EMAIL(
            "email",
            UserEntityPart.PROFILE,
            "email",
            UserListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    USERNAME(
            "username",
            UserEntityPart.USER,
            "username",
            UserListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.CONTAINS, FilterOperator.STARTS_WITH),
            true),
    PHONE_NUMBER(
            "phoneNumber",
            UserEntityPart.PROFILE,
            "contactNumber",
            UserListValueType.STRING,
            Set.of(FilterOperator.EQ, FilterOperator.STARTS_WITH),
            false),
    DOB(
            "dob",
            UserEntityPart.PROFILE,
            "dateOfBirth",
            UserListValueType.LOCAL_DATE,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    CREATED_AT(
            "createdAt",
            UserEntityPart.USER,
            "onboardingDate",
            UserListValueType.INSTANT,
            Set.of(FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true),
    STATUS(
            "status",
            UserEntityPart.PROFILE,
            "status",
            UserListValueType.USER_STATUS,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    BROKERAGE_TYPE(
            "brokerageType",
            UserEntityPart.PROFILE,
            "brokerageType",
            UserListValueType.BROKERAGE_TYPE,
            Set.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN),
            true),
    BROKERAGE_VALUE(
            "brokerageValue",
            UserEntityPart.PROFILE,
            "brokerageValue",
            UserListValueType.BIG_DECIMAL,
            Set.of(FilterOperator.EQ, FilterOperator.GT, FilterOperator.GTE, FilterOperator.LT, FilterOperator.LTE),
            true);

    private final String apiName;
    private final UserEntityPart entityPart;
    private final String attributeName;
    private final UserListValueType valueType;
    private final Set<FilterOperator> allowedOperators;
    private final boolean sortable;

    UserListField(
            String apiName,
            UserEntityPart entityPart,
            String attributeName,
            UserListValueType valueType,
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

    public UserEntityPart entityPart() {
        return entityPart;
    }

    public String attributeName() {
        return attributeName;
    }

    public UserListValueType valueType() {
        return valueType;
    }

    public Set<FilterOperator> allowedOperators() {
        return allowedOperators;
    }

    public boolean sortable() {
        return sortable;
    }

    public static Optional<UserListField> fromApiName(String apiName) {
        return Arrays.stream(values())
                .filter(field -> field.apiName.equals(apiName))
                .findFirst();
    }
}
