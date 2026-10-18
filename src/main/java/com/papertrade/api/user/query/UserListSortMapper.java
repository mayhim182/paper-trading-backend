package com.papertrade.api.user.query;

import java.util.List;
import org.springframework.data.domain.Sort;

public final class UserListSortMapper {

    private UserListSortMapper() {}

    public static Sort toSort(List<UserListSort> sorts) {
        if (sorts.isEmpty()) {
            return Sort.by(Sort.Order.asc("userId"));
        }
        List<Sort.Order> orders = sorts.stream()
                .map(sort -> new Sort.Order(sort.direction(), toProperty(sort.field())))
                .toList();
        return Sort.by(orders);
    }

    private static String toProperty(UserListField field) {
        if (field.entityPart() == UserEntityPart.USER) {
            return field.attributeName();
        }
        return "profile." + field.attributeName();
    }
}
