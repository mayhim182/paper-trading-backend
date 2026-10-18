package com.papertrade.api.user.query;

import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.InvalidUserListQueryException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

final class UserFilterValueCoercer {

    private UserFilterValueCoercer() {}

    static String asString(UserListFilter filter) {
        return filter.value().trim();
    }

    static LocalDate asLocalDate(UserListFilter filter) {
        try {
            return LocalDate.parse(filter.value().trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidUserListQueryException(
                    "Invalid date value for field " + filter.field().apiName() + ": expected ISO-8601 date");
        }
    }

    static Instant asInstant(UserListFilter filter) {
        try {
            return Instant.parse(filter.value().trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidUserListQueryException(
                    "Invalid date-time value for field " + filter.field().apiName() + ": expected ISO-8601 instant");
        }
    }

    static UserStatus asUserStatus(UserListFilter filter) {
        String raw = filter.value().trim();
        try {
            return UserStatus.valueOf(raw.toLowerCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidUserListQueryException(
                    "Invalid status value for field " + filter.field().apiName() + ": " + raw);
        }
    }

    static List<UserStatus> asUserStatusList(UserListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> {
                    try {
                        return UserStatus.valueOf(value.toLowerCase());
                    } catch (IllegalArgumentException ex) {
                        throw new InvalidUserListQueryException(
                                "Invalid status value for field " + filter.field().apiName() + ": " + value);
                    }
                })
                .toList();
    }
}
