package com.papertrade.api.purse.dto;

import com.papertrade.api.domain.PurseImportStatus;
import com.papertrade.api.purse.model.PurseImportResultDocument;
import java.time.Instant;
import java.util.UUID;

public record PurseImportHistoryItem(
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
