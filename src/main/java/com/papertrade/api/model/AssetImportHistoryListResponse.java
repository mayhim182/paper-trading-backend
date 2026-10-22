package com.papertrade.api.model;

import java.util.List;

public record AssetImportHistoryListResponse(
        List<AssetImportHistoryItem> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
