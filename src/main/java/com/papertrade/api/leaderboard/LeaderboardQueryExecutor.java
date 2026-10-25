package com.papertrade.api.leaderboard;

import com.papertrade.api.enums.LeaderboardMetric;
import com.papertrade.api.model.response.LeaderboardEntryResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class LeaderboardQueryExecutor {

    private static final String USER_METRICS_FROM = """
            FROM users u
            LEFT JOIN (
                SELECT user_id, SUM(realised_pnl) AS realised_total
                FROM transactions
                WHERE transaction_type = 'SELL'
                  AND timestamp >= :from
                  AND timestamp <= :to
                GROUP BY user_id
            ) r ON r.user_id = u.user_id
            LEFT JOIN (
                SELECT user_id, SUM(transaction_amount) AS invested_total
                FROM transactions
                WHERE transaction_type = 'BUY'
                  AND timestamp >= :from
                  AND timestamp <= :to
                GROUP BY user_id
            ) i ON i.user_id = u.user_id
            LEFT JOIN (
                SELECT up.user_id, up.balance
                FROM user_purse up
                INNER JOIN (
                    SELECT user_id, MAX(purse_entry_id) AS max_id
                    FROM user_purse
                    GROUP BY user_id
                ) latest ON latest.user_id = up.user_id AND latest.max_id = up.purse_entry_id
            ) p ON p.user_id = u.user_id
            WHERE u.role = 'USER'
            """;

    private final EntityManager entityManager;

    public LeaderboardQueryExecutor(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Page<LeaderboardEntryResponse> find(LeaderboardMetric metric, Instant from, Instant to, Pageable pageable) {
        long total = countUsers();
        List<LeaderboardEntryResponse> content = fetchPage(metric, from, to, pageable);
        return new PageImpl<>(content, pageable, total);
    }

    private long countUsers() {
        Query query = entityManager.createNativeQuery("SELECT COUNT(*) FROM users u WHERE u.role = 'USER'");
        return ((Number) query.getSingleResult()).longValue();
    }

    @SuppressWarnings("unchecked")
    private List<LeaderboardEntryResponse> fetchPage(
            LeaderboardMetric metric, Instant from, Instant to, Pageable pageable) {
        String rankValueExpr = metric == LeaderboardMetric.REALISED_PROFIT
                ? "COALESCE(r.realised_total, 0)"
                : "COALESCE(i.invested_total, 0)";
        String dataSql = "SELECT u.user_id, u.username, " + rankValueExpr + " AS rank_value " + USER_METRICS_FROM
                + orderByClause(metric);
        Query query = entityManager.createNativeQuery(dataSql);
        query.setParameter("from", from);
        query.setParameter("to", to);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        List<Object[]> rows = query.getResultList();
        List<LeaderboardEntryResponse> entries = new ArrayList<>(rows.size());
        long baseRank = pageable.getOffset() + 1;
        for (int i = 0; i < rows.size(); i++) {
            entries.add(mapRow(rows.get(i), (int) baseRank + i));
        }
        return entries;
    }

    private static String orderByClause(LeaderboardMetric metric) {
        if (metric == LeaderboardMetric.REALISED_PROFIT) {
            return """
                     ORDER BY COALESCE(r.realised_total, 0) DESC,
                              COALESCE(i.invested_total, 0) DESC,
                              COALESCE(p.balance, 0) DESC,
                              u.username ASC""";
        }
        return """
                 ORDER BY COALESCE(i.invested_total, 0) DESC,
                          COALESCE(r.realised_total, 0) DESC,
                          COALESCE(p.balance, 0) DESC,
                          u.username ASC""";
    }

    private static LeaderboardEntryResponse mapRow(Object[] row, int rank) {
        Long userId = ((Number) row[0]).longValue();
        String username = (String) row[1];
        BigDecimal value = toBigDecimal(row[2]).setScale(2, RoundingMode.HALF_UP);
        return new LeaderboardEntryResponse(rank, userId, username, value);
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(value.toString());
    }
}
