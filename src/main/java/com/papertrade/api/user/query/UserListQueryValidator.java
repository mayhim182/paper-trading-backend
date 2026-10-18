package com.papertrade.api.user.query;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidUserListQueryException;
import org.springframework.stereotype.Component;

@Component
public class UserListQueryValidator {

    private final PaperTradeProperties properties;

    public UserListQueryValidator(PaperTradeProperties properties) {
        this.properties = properties;
    }

    public void validate(UserListQuery query) {
        var limits = properties.getUserList();
        if (query.page() < 0) {
            throw new InvalidUserListQueryException("Page index must be greater than or equal to 0");
        }
        if (query.size() < 1 || query.size() > limits.getMaxPageSize()) {
            throw new InvalidUserListQueryException(
                    "Page size must be between 1 and " + limits.getMaxPageSize());
        }
        if (query.filters().size() > limits.getMaxFilters()) {
            throw new InvalidUserListQueryException(
                    "Too many filters; maximum allowed is " + limits.getMaxFilters());
        }
        if (query.sorts().size() > limits.getMaxSortFields()) {
            throw new InvalidUserListQueryException(
                    "Too many sort fields; maximum allowed is " + limits.getMaxSortFields());
        }
        for (UserListFilter filter : query.filters()) {
            if (!filter.field().allowedOperators().contains(filter.operator())) {
                throw new InvalidUserListQueryException("Operator " + filter.operator().apiName()
                        + " is not allowed for field: " + filter.field().apiName());
            }
        }
        for (UserListSort sort : query.sorts()) {
            if (!sort.field().sortable()) {
                throw new InvalidUserListQueryException("Field is not sortable: " + sort.field().apiName());
            }
        }
    }
}
