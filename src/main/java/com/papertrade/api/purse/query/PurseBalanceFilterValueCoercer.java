package com.papertrade.api.purse.query;

import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.InvalidPurseBalanceListQueryException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

final class PurseBalanceFilterValueCoercer {

    private PurseBalanceFilterValueCoercer() {}

    static String asString(PurseBalanceListFilter filter) {
        return filter.value().trim();
    }

    static Long asLong(PurseBalanceListFilter filter) {
        try {
            return Long.parseLong(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw new InvalidPurseBalanceListQueryException(
                    "Invalid numeric value for field " + filter.field().apiName());
        }
    }

    static BigDecimal asBigDecimal(PurseBalanceListFilter filter) {
        try {
            return new BigDecimal(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw new InvalidPurseBalanceListQueryException(
                    "Invalid decimal value for field " + filter.field().apiName());
        }
    }

    static Instant asInstant(PurseBalanceListFilter filter) {
        try {
            return Instant.parse(filter.value().trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidPurseBalanceListQueryException(
                    "Invalid date-time value for field " + filter.field().apiName() + ": expected ISO-8601 instant");
        }
    }

    static UserStatus asUserStatus(PurseBalanceListFilter filter) {
        String raw = filter.value().trim();
        try {
            return UserStatus.valueOf(raw.toLowerCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidPurseBalanceListQueryException(
                    "Invalid status value for field " + filter.field().apiName());
        }
    }

    static List<UserStatus> asUserStatusList(PurseBalanceListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .map(token -> {
                    try {
                        return UserStatus.valueOf(token.toLowerCase());
                    } catch (IllegalArgumentException ex) {
                        throw new InvalidPurseBalanceListQueryException(
                                "Invalid status value in list for field " + filter.field().apiName());
                    }
                })
                .toList();
    }
}
