package com.papertrade.api.trade.query;

import java.util.List;

public record TradeListQuery(int page, int size, List<TradeListFilter> filters, List<TradeListSort> sorts) {}
