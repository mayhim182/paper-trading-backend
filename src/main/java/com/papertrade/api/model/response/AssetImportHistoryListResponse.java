package com.papertrade.api.model.response;

import java.util.List;

public record AssetImportHistoryListResponse(
        List<AssetImportHistoryItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
