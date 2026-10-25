package com.papertrade.api.trade.query;

import java.util.List;
import org.springframework.data.domain.Sort;

public final class TradeListSortMapper {

    private TradeListSortMapper() {}

    public static Sort toSort(List<TradeListSort> sorts) {
        if (sorts.isEmpty()) {
            return Sort.by(Sort.Order.desc("timestamp"));
        }
        List<Sort.Order> orders = sorts.stream()
                .map(sort -> new Sort.Order(sort.direction(), sort.field().attributeName()))
                .toList();
        return Sort.by(orders);
    }
}
