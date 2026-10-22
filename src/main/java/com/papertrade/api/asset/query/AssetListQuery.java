package com.papertrade.api.asset.query;

import java.util.List;

public record AssetListQuery(
    int page,
    int size,
    List<AssetListFilter> filters,
    List<AssetListSort> sorts

) {}
