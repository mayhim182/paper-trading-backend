package com.papertrade.api.model.response;

import com.papertrade.api.asset.imports.model.AssetImportResultDocument;
import com.papertrade.api.asset.imports.model.AssetImportRowOutcome;
import com.papertrade.api.enums.AssetImportStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssetImportResponse(
        UUID importId,
        AssetImportStatus status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String fatalError,
        AssetImportResultDocument.Progress progress,
        AssetImportResultDocument.Summary summary,
        List<AssetImportRowOutcome> rows) {}
