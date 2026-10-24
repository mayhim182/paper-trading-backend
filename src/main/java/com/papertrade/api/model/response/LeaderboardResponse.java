package com.papertrade.api.model.response;

import java.util.List;

public record LeaderboardResponse(
        List<LeaderboardEntryResponse> content, int page, int size, long totalElements, int totalPages) {}
