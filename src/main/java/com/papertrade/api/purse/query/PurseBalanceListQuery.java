package com.papertrade.api.purse.query;

import java.util.List;

public record PurseBalanceListQuery(int page, int size, List<PurseBalanceListFilter> filters, List<PurseBalanceListSort> sorts) {}
