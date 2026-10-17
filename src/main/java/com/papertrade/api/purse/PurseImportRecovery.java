package com.papertrade.api.purse;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.PurseImport;
import com.papertrade.api.domain.PurseImportStatus;
import com.papertrade.api.repository.PurseImportRepository;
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
public class PurseImportRecovery {

    private static final Logger log = LoggerFactory.getLogger(PurseImportRecovery.class);

    private final PurseImportRepository purseImportRepository;
    private final int staleProcessingMinutes;

    public PurseImportRecovery(PurseImportRepository purseImportRepository, PaperTradeProperties properties) {
        this.purseImportRepository = purseImportRepository;
        this.staleProcessingMinutes = properties.getPurseImport().getStaleProcessingMinutes();
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void requeueStaleProcessingJobs() {
        Instant staleBefore = Instant.now().minus(staleProcessingMinutes, ChronoUnit.MINUTES);
        List<PurseImport> stale = purseImportRepository.findByStatusOrderByCreatedAtAsc(PurseImportStatus.PROCESSING);
        for (PurseImport job : stale) {
            if (job.getStartedAt() != null && job.getStartedAt().isBefore(staleBefore)) {
                job.setStatus(PurseImportStatus.QUEUED);
                job.setStartedAt(null);
                purseImportRepository.save(job);
                log.info("Re-queued stale purse import {}", job.getImportId());
            }
        }
    }
}
