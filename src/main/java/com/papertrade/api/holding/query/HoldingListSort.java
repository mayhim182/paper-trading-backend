package com.papertrade.api.holding.query;

import org.springframework.data.domain.Sort;

public record HoldingListSort(HoldingListField field, Sort.Direction direction) {}
