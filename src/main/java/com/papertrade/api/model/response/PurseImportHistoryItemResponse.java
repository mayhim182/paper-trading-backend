package com.papertrade.api.model.response;

import com.papertrade.api.enums.PurseImportStatus;
import com.papertrade.api.purse.model.PurseImportResultDocument;
import java.time.Instant;
import java.util.UUID;

public record PurseImportHistoryItemResponse(
        UUID importId,
        PurseImportStatus status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String fatalError,
        PurseImportResultDocument.Progress progress,
        PurseImportResultDocument.Summary summary
) {}
