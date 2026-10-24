package com.papertrade.api.model.response;

import java.util.List;

public record AssetListResponse(
        List<AssetResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
