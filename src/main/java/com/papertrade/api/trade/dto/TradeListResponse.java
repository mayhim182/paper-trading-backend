package com.papertrade.api.trade.dto;

import java.util.List;

public record TradeListResponse(
        List<TradeTransactionResponse> content, int page, int size, long totalElements, int totalPages) {}
