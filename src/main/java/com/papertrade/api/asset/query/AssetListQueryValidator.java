package com.papertrade.api.asset.query;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import org.springframework.stereotype.Component;

@Component
public class AssetListQueryValidator {

    private final PaperTradeProperties properties;

    public AssetListQueryValidator(PaperTradeProperties properties) {
        this.properties = properties;
    }

    public void validate(AssetListQuery query) {
        var limits = properties.getAssetList();
        if (query.page() < 0) {
            throw new InvalidAssetListQueryException("Page index must be greater than or equal to 0");
        }
        if (query.size() < 1 || query.size() > limits.getMaxPageSize()) {
            throw new InvalidAssetListQueryException("Page size must be between 1 and " + limits.getMaxPageSize());
        }
        if (query.filters().size() > limits.getMaxFilters()) {
            throw new InvalidAssetListQueryException("Too many filters; maximum allowed is " + limits.getMaxFilters());
        }
        if (query.sorts().size() > limits.getMaxSortFields()) {
            throw new InvalidAssetListQueryException("Too many sort fields; maximum allowed is " + limits.getMaxSortFields());
        }
        for (AssetListFilter filter : query.filters()) {
            if (!filter.field().allowedOperators().contains(filter.operator())) {
                throw new InvalidAssetListQueryException("Operator " + filter.operator().apiName() + " is not allowed for field: " + filter.field().apiName());
            }
        }
        for (AssetListSort sort : query.sorts()) {
            if (!sort.field().sortable()) {
                throw new InvalidAssetListQueryException("Field is not sortable: " + sort.field().apiName());
            }
        }
    }
}
