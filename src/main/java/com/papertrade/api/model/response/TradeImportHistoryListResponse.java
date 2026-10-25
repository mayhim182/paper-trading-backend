package com.papertrade.api.model.response;

import java.util.List;

public record TradeImportHistoryListResponse(
        List<TradeImportHistoryItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {}
