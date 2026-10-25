package com.papertrade.api.model.response;

import java.util.List;

public record PurseBalanceListResponse(
        List<PurseBalanceListItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
