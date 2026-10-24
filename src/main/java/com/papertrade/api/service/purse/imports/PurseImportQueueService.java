package com.papertrade.api.service.purse.imports;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PurseImportQueueService {

    private final JdbcTemplate jdbcTemplate;

    public PurseImportQueueService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Claims the oldest queued import for processing (PostgreSQL SKIP LOCKED).
     */
    public Optional<UUID> claimNextQueuedImport() {
        String sql =
                """
                UPDATE purse_import
                SET status = 'PROCESSING', started_at = CURRENT_TIMESTAMP
                WHERE import_id = (
                    SELECT import_id FROM purse_import
                    WHERE status = 'QUEUED'
                    ORDER BY created_at
                    FOR UPDATE SKIP LOCKED
                    LIMIT 1
                )
                RETURNING import_id
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> (UUID) rs.getObject("import_id")).stream()
                .findFirst();
    }
}
