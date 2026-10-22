package com.papertrade.api.purse.dto;

import java.util.List;

public record PurseImportHistoryListResponse(
        List<PurseImportHistoryItem> content, int page, int size, long totalElements, int totalPages) {}
