package com.papertrade.api.purse.dto;

import com.papertrade.api.domain.PurseImportStatus;
import java.time.Instant;
import java.util.UUID;

public record PurseImportSummaryResponse(
        UUID importId,
        PurseImportStatus status,
        String fileName,
        Long uploadedBy,
        Instant createdAt,
        Instant finishedAt) {}
