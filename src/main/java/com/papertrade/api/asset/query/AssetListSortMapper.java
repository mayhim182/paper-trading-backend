package com.papertrade.api.asset.query;

import java.util.List;
import org.springframework.data.domain.Sort;

public final class AssetListSortMapper {

    private AssetListSortMapper() {}

    public static Sort toSort(List<AssetListSort> sorts) {
        if (sorts.isEmpty()) {
            return Sort.by(Sort.Order.asc("assetId"));
        }
        List<Sort.Order> orders = sorts.stream()
                .map(sort -> new Sort.Order(sort.direction(), sort.field().attributeName()))
                .toList();
        return Sort.by(orders);
    }
}
