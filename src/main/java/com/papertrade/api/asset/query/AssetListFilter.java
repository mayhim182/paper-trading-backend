package com.papertrade.api.asset.query;

import com.papertrade.api.enums.FilterOperator;

public record AssetListFilter(
    AssetListField field,
    FilterOperator operator,
    String value

) {}
