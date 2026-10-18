package com.papertrade.api.enums;

import java.util.Optional;

public enum FilterOperator {
    EQ("eq"),
    NE("ne"),
    CONTAINS("contains"),
    STARTS_WITH("startsWith"),
    GT("gt"),
    GTE("gte"),
    LT("lt"),
    LTE("lte"),
    IN("in");

    private final String apiName;

    FilterOperator(String apiName) {
        this.apiName = apiName;
    }

    public String apiName() {
        return apiName;
    }

    public static Optional<FilterOperator> fromApiName(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim();
        for (FilterOperator operator : values()) {
            if (operator.apiName.equals(normalized)) {
                return Optional.of(operator);
            }
        }
        return Optional.empty();
    }
}
