package com.papertrade.api.trade.query;

import org.springframework.data.domain.Sort;

public record TradeListSort(TradeListField field, Sort.Direction direction) {}
