package com.papertrade.api.asset.imports;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.AssetImport;
import com.papertrade.api.enums.AssetImportStatus;
import com.papertrade.api.repository.AssetImportRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AssetImportRecovery {

    private static final Logger log = LoggerFactory.getLogger(AssetImportRecovery.class);

    private final AssetImportRepository assetImportRepository;
    private final int staleProcessingMinutes;

    public AssetImportRecovery(AssetImportRepository assetImportRepository, PaperTradeProperties properties) {
        this.assetImportRepository = assetImportRepository;
        this.staleProcessingMinutes = properties.getAssetImport().getStaleProcessingMinutes();
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void requeueStaleProcessingJobs() {
        Instant staleBefore = Instant.now().minus(staleProcessingMinutes, ChronoUnit.MINUTES);
        List<AssetImport> stale = assetImportRepository.findByStatusOrderByCreatedAtAsc(AssetImportStatus.PROCESSING);
        for (AssetImport job : stale) {
            if (job.getStartedAt() != null && job.getStartedAt().isBefore(staleBefore)) {
                job.setStatus(AssetImportStatus.QUEUED);
                job.setStartedAt(null);
                assetImportRepository.save(job);
                log.info("Re-queued stale asset import {}", job.getImportId());
            }
        }
    }
}
