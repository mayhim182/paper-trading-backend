package com.papertrade.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import java.util.Optional;

public enum LeaderboardMetric {
    REALISED_PROFIT("realisedProfit"),
    INVESTED_AMOUNT("investedAmount");

    private final String apiName;

    LeaderboardMetric(String apiName) {
        this.apiName = apiName;
    }

    @JsonValue
    public String apiName() {
        return apiName;
    }

    @JsonCreator
    public static LeaderboardMetric fromJson(String value) {
        return fromApiName(value).orElse(REALISED_PROFIT);
    }

    public static Optional<LeaderboardMetric> fromApiName(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(metric -> metric.apiName.equalsIgnoreCase(normalized))
                .findFirst();
    }

    public static LeaderboardMetric fromApiNameOrDefault(String value) {
        return fromApiName(value).orElse(REALISED_PROFIT);
    }
}
