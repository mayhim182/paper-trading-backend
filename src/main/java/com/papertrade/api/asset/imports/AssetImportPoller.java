package com.papertrade.api.asset.imports;

import com.papertrade.api.service.asset.imports.AssetImportQueueService;
import com.papertrade.api.service.asset.imports.AssetImportWorker;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "paper-trade.asset-import.poller-enabled", havingValue = "true", matchIfMissing = true)
public class AssetImportPoller {

    private static final Logger log = LoggerFactory.getLogger(AssetImportPoller.class);

    private final AssetImportQueueService queueService;
    private final AssetImportWorker worker;

    public AssetImportPoller(AssetImportQueueService queueService, AssetImportWorker worker) {
        this.queueService = queueService;
        this.worker = worker;
    }

    @Scheduled(fixedDelayString = "${paper-trade.asset-import.poll-delay-ms:3000}")
    public void poll() {
        queueService.claimNextQueuedImport().ifPresent(this::processSafely);
    }

    private void processSafely(UUID importId) {
        try {
            worker.processImport(importId);
        } catch (Throwable ex) {
            log.error("Asset import {} failed unexpectedly", importId, ex);
            worker.markImportFailed(importId, ex.getMessage() != null ? ex.getMessage() : "Import failed unexpectedly");
        }
    }
}
