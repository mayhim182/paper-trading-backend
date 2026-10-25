package com.papertrade.api.purse.query;

import com.papertrade.api.enums.FilterOperator;

public record PurseBalanceListFilter(PurseBalanceListField field, FilterOperator operator, String value) {}
