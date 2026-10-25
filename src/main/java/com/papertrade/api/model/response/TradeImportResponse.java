package com.papertrade.api.model.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TradeImportResponse(
        UUID importId,
        String status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String fatalError,
        Progress progress,
        Summary summary,
        List<TradeImportRowResult> rows) {

    public record Progress(int processedRows, int totalRows) {}

    public record Summary(int totalRows, int successRows, int failedRows) {}

    public record TradeImportRowResult(int lineNumber, String username, Long userId, String status, String error) {}
}
