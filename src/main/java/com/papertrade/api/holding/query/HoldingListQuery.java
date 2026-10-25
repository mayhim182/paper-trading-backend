package com.papertrade.api.holding.query;

import java.util.List;

public record HoldingListQuery(int page, int size, List<HoldingListFilter> filters, List<HoldingListSort> sorts) {}
