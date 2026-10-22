package com.papertrade.api.model;

import com.papertrade.api.asset.imports.model.AssetImportResultDocument;
import com.papertrade.api.enums.AssetImportStatus;
import java.time.Instant;
import java.util.UUID;

public record AssetImportHistoryItem(
        UUID importId,
        AssetImportStatus status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String fatalError,
        AssetImportResultDocument.Progress progress,
        AssetImportResultDocument.Summary summary
) {}
