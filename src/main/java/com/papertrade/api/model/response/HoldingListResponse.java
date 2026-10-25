package com.papertrade.api.model.response;

import java.util.List;

public record HoldingListResponse(
        List<HoldingResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
