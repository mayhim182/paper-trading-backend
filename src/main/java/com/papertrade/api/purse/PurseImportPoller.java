package com.papertrade.api.purse;

import com.papertrade.api.service.purse.imports.PurseImportQueueService;
import com.papertrade.api.service.purse.imports.PurseImportWorker;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "paper-trade.purse-import.poller-enabled", havingValue = "true", matchIfMissing = true)
public class PurseImportPoller {

    private static final Logger log = LoggerFactory.getLogger(PurseImportPoller.class);

    private final PurseImportQueueService queueService;
    private final PurseImportWorker worker;

    public PurseImportPoller(PurseImportQueueService queueService, PurseImportWorker worker) {
        this.queueService = queueService;
        this.worker = worker;
    }

    @Scheduled(fixedDelayString = "${paper-trade.purse-import.poll-delay-ms:3000}")
    public void poll() {
        queueService.claimNextQueuedImport().ifPresent(this::processSafely);
    }

    private void processSafely(UUID importId) {
        try {
            worker.processImport(importId);
        } catch (Exception ex) {
            log.error("Purse import {} failed unexpectedly", importId, ex);
        }
    }
}
