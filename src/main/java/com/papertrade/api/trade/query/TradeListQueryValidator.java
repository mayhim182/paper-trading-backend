package com.papertrade.api.trade.query;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidTradeListQueryException;
import org.springframework.stereotype.Component;

@Component
public class TradeListQueryValidator {

    private final PaperTradeProperties properties;

    public TradeListQueryValidator(PaperTradeProperties properties) {
        this.properties = properties;
    }

    public void validate(TradeListQuery query, Long scopedUserId) {
        var limits = properties.getTradeList();
        if (query.page() < 0) {
            throw new InvalidTradeListQueryException("Page index must be greater than or equal to 0");
        }
        if (query.size() < 1 || query.size() > limits.getMaxPageSize()) {
            throw new InvalidTradeListQueryException("Page size must be between 1 and " + limits.getMaxPageSize());
        }
        if (query.filters().size() > limits.getMaxFilters()) {
            throw new InvalidTradeListQueryException("Too many filters; maximum allowed is " + limits.getMaxFilters());
        }
        if (query.sorts().size() > limits.getMaxSortFields()) {
            throw new InvalidTradeListQueryException(
                    "Too many sort fields; maximum allowed is " + limits.getMaxSortFields());
        }
        for (TradeListFilter filter : query.filters()) {
            if (scopedUserId != null
                    && (filter.field() == TradeListField.USER_ID || filter.field() == TradeListField.USERNAME)) {
                throw new InvalidTradeListQueryException(
                        filter.field().apiName() + " filter is not allowed for user-scoped trade list");
            }
            if (!filter.field().allowedOperators().contains(filter.operator())) {
                throw new InvalidTradeListQueryException(
                        "Operator " + filter.operator().apiName() + " is not allowed for field: "
                                + filter.field().apiName());
            }
        }
        for (TradeListSort sort : query.sorts()) {
            if (!sort.field().sortable()) {
                throw new InvalidTradeListQueryException("Field is not sortable: " + sort.field().apiName());
            }
        }
    }
}
