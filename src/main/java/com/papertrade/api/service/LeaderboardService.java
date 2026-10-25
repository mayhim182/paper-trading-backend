package com.papertrade.api.service;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.enums.LeaderboardMetric;
import com.papertrade.api.exception.InvalidLeaderboardQueryException;
import com.papertrade.api.leaderboard.LeaderboardQueryExecutor;
import com.papertrade.api.model.response.LeaderboardEntryResponse;
import com.papertrade.api.model.response.LeaderboardResponse;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaderboardService {

    private final LeaderboardQueryExecutor leaderboardQueryExecutor;
    private final PaperTradeProperties properties;

    public LeaderboardService(LeaderboardQueryExecutor leaderboardQueryExecutor, PaperTradeProperties properties) {
        this.leaderboardQueryExecutor = leaderboardQueryExecutor;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse leaderboard(
            String metricParam, Instant from, Instant to, int page, int size) {
        LeaderboardMetric metric = LeaderboardMetric.fromApiNameOrDefault(metricParam);
        if (metricParam != null && !metricParam.isBlank() && LeaderboardMetric.fromApiName(metricParam).isEmpty()) {
            throw new InvalidLeaderboardQueryException("Unknown leaderboard metric: " + metricParam);
        }
        validateDateRange(from, to);
        validatePagination(page, size);

        Page<LeaderboardEntryResponse> result =
                leaderboardQueryExecutor.find(metric, from, to, PageRequest.of(page, size));
        return new LeaderboardResponse(
                metric,
                from,
                to,
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    private void validateDateRange(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new InvalidLeaderboardQueryException("Both from and to are required");
        }
        if (from.isAfter(to)) {
            throw new InvalidLeaderboardQueryException("from must not be after to");
        }
    }

    private void validatePagination(int page, int size) {
        int maxPageSize = properties.getUserList().getMaxPageSize();
        if (page < 0) {
            throw new InvalidLeaderboardQueryException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > maxPageSize) {
            throw new InvalidLeaderboardQueryException("Page size must be between 1 and " + maxPageSize);
        }
    }
}
