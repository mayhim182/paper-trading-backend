package com.papertrade.api.model.response;

import com.papertrade.api.enums.LeaderboardMetric;
import java.time.Instant;
import java.util.List;

public record LeaderboardResponse(
        LeaderboardMetric metric,
        Instant from,
        Instant to,
        List<LeaderboardEntryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {}
