package com.papertrade.api.model.response;

import java.time.Instant;
import java.util.UUID;

public record TradeImportHistoryItemResponse(
        UUID importId,
        String status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String fatalError,
        TradeImportResponse.Progress progress,
        TradeImportResponse.Summary summary) {}
