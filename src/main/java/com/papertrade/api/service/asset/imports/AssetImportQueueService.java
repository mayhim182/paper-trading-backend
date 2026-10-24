package com.papertrade.api.service.asset.imports;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AssetImportQueueService {

    private final JdbcTemplate jdbcTemplate;

    public AssetImportQueueService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UUID> claimNextQueuedImport() {
        String sql =
                """
                UPDATE asset_import
                SET status = 'PROCESSING', started_at = CURRENT_TIMESTAMP
                WHERE import_id = (
                    SELECT import_id FROM asset_import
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
