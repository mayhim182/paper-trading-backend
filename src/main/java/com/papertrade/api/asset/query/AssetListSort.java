package com.papertrade.api.asset.query;

import org.springframework.data.domain.Sort;

public record AssetListSort(
    AssetListField field,
    Sort.Direction direction

) {}
