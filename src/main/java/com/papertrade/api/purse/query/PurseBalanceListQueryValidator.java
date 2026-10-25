package com.papertrade.api.purse.query;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidPurseBalanceListQueryException;
import org.springframework.stereotype.Component;

@Component
public class PurseBalanceListQueryValidator {

    private final PaperTradeProperties properties;

    public PurseBalanceListQueryValidator(PaperTradeProperties properties) {
        this.properties = properties;
    }

    public void validate(PurseBalanceListQuery query) {
        var limits = properties.getUserList();
        if (query.page() < 0) {
            throw new InvalidPurseBalanceListQueryException("Page index must be greater than or equal to 0");
        }
        if (query.size() < 1 || query.size() > limits.getMaxPageSize()) {
            throw new InvalidPurseBalanceListQueryException("Page size must be between 1 and " + limits.getMaxPageSize());
        }
        if (query.filters().size() > limits.getMaxFilters()) {
            throw new InvalidPurseBalanceListQueryException("Too many filters; maximum allowed is " + limits.getMaxFilters());
        }
        if (query.sorts().size() > limits.getMaxSortFields()) {
            throw new InvalidPurseBalanceListQueryException(
                    "Too many sort fields; maximum allowed is " + limits.getMaxSortFields());
        }
        for (PurseBalanceListFilter filter : query.filters()) {
            if (!filter.field().allowedOperators().contains(filter.operator())) {
                throw new InvalidPurseBalanceListQueryException(
                        "Operator " + filter.operator().apiName() + " is not allowed for field: " + filter.field().apiName());
            }
        }
        for (PurseBalanceListSort sort : query.sorts()) {
            if (!sort.field().sortable()) {
                throw new InvalidPurseBalanceListQueryException("Field is not sortable: " + sort.field().apiName());
            }
        }
    }
}
