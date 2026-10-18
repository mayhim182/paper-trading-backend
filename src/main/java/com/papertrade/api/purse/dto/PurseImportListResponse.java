package com.papertrade.api.purse.dto;

import java.util.List;

public record PurseImportListResponse(
        List<PurseImportSummaryResponse> content, int page, int size, long totalElements, int totalPages) {}
