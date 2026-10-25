package com.papertrade.api.holding.query;

import com.papertrade.api.enums.FilterOperator;

public record HoldingListFilter(HoldingListField field, FilterOperator operator, String value) {}
