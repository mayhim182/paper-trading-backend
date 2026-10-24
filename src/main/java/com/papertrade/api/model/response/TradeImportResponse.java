package com.papertrade.api.model.response;

import java.util.List;
import java.util.UUID;

public record TradeImportResponse(
        UUID importId,
        String status,
        int totalRows,
        int successRows,
        int failedRows,
        List<TradeImportRowResult> rows) {

    public record TradeImportRowResult(int lineNumber, String username, Long userId, String status, String error) {}
}
