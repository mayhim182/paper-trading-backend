package com.papertrade.api.model.response;

import java.util.List;

public record PagedListResponse<T>(
        List<T> content, int page, int size, long totalElements, int totalPages) {}
