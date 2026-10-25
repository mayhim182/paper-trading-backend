package com.papertrade.api.trade.query;

import com.papertrade.api.enums.FilterOperator;

public record TradeListFilter(TradeListField field, FilterOperator operator, String value) {}
