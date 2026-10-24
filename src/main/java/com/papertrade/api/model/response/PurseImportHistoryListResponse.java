package com.papertrade.api.model.response;

import java.util.List;

public record PurseImportHistoryListResponse(
        List<PurseImportHistoryItemResponse> content, int page, int size, long totalElements, int totalPages) {}
