package com.papertrade.api.model.response;

import java.util.List;

public record TradeListResponse(
        List<TradeTransactionResponse> content, int page, int size, long totalElements, int totalPages) {}
