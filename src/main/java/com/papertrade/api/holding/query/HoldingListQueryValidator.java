package com.papertrade.api.holding.query;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidHoldingListQueryException;
import org.springframework.stereotype.Component;

@Component
public class HoldingListQueryValidator {

    private final PaperTradeProperties properties;

    public HoldingListQueryValidator(PaperTradeProperties properties) {
        this.properties = properties;
    }

    public void validate(HoldingListQuery query) {
        var limits = properties.getHoldingList();
        if (query.page() < 0) {
            throw new InvalidHoldingListQueryException("Page index must be greater than or equal to 0");
        }
        if (query.size() < 1 || query.size() > limits.getMaxPageSize()) {
            throw new InvalidHoldingListQueryException("Page size must be between 1 and " + limits.getMaxPageSize());
        }
        if (query.filters().size() > limits.getMaxFilters()) {
            throw new InvalidHoldingListQueryException("Too many filters; maximum allowed is " + limits.getMaxFilters());
        }
        if (query.sorts().size() > limits.getMaxSortFields()) {
            throw new InvalidHoldingListQueryException(
                    "Too many sort fields; maximum allowed is " + limits.getMaxSortFields());
        }
        for (HoldingListFilter filter : query.filters()) {
            if (!filter.field().allowedOperators().contains(filter.operator())) {
                throw new InvalidHoldingListQueryException(
                        "Operator " + filter.operator().apiName() + " is not allowed for field: "
                                + filter.field().apiName());
            }
        }
        for (HoldingListSort sort : query.sorts()) {
            if (!sort.field().sortable()) {
                throw new InvalidHoldingListQueryException("Field is not sortable: " + sort.field().apiName());
            }
        }
    }
}
