package com.papertrade.api.purse.query;

import org.springframework.data.domain.Sort;

public record PurseBalanceListSort(PurseBalanceListField field, Sort.Direction direction) {}
