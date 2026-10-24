package com.papertrade.api.service.purse.imports;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.purse.PurseImportCsvParser;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.domain.PurseImport;
import com.papertrade.api.enums.PurseImportStatus;
import com.papertrade.api.purse.model.PurseImportParsedRow;
import com.papertrade.api.purse.model.PurseImportResultDocument;
import com.papertrade.api.purse.model.PurseImportRowOutcome;
import com.papertrade.api.repository.PurseImportRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurseImportWorker {

    private final PurseImportRepository purseImportRepository;
    private final PurseImportCsvParser csvParser;
    private final PurseImportRowProcessor rowProcessor;
    private final PurseImportStorageService storageService;
    private final ObjectMapper objectMapper;
    private final int maxRows;

    public PurseImportWorker(
            PurseImportRepository purseImportRepository,
            PurseImportCsvParser csvParser,
            PurseImportRowProcessor rowProcessor,
            PurseImportStorageService storageService,
            ObjectMapper objectMapper,
            PaperTradeProperties properties) {
        this.purseImportRepository = purseImportRepository;
        this.csvParser = csvParser;
        this.rowProcessor = rowProcessor;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
        this.maxRows = properties.getPurseImport().getMaxRows();
    }

    @Transactional
    public void processImport(UUID importId) {
        PurseImport importJob = purseImportRepository
                .findById(importId)
                .orElseThrow(() -> new PurseImportException("Import not found: " + importId));

        if (importJob.getStatus() != PurseImportStatus.QUEUED
                && importJob.getStatus() != PurseImportStatus.PROCESSING) {
            return;
        }

        if (importJob.getStatus() == PurseImportStatus.QUEUED) {
            importJob.setStatus(PurseImportStatus.PROCESSING);
            importJob.setStartedAt(Instant.now());
            purseImportRepository.save(importJob);
        }

        PurseImportResultDocument document = readDocument(importJob);
        UUID batchTransactionId = importJob.getImportId();
        Long initiatorId = importJob.getUploadedBy();

        try {
            List<PurseImportParsedRow> rows = csvParser.parse(Path.of(importJob.getStoragePath()));
            if (rows.size() > maxRows) {
                failImport(importJob, document, "File exceeds maximum of " + maxRows + " rows");
                return;
            }

            document.getProgress().setTotalRows(rows.size());
            persistDocument(importJob, document);

            List<PurseImportRowOutcome> outcomes = new ArrayList<>();
            int processed = 0;
            int success = 0;
            int failed = 0;

            for (PurseImportParsedRow row : rows) {
                PurseImportRowOutcome outcome = rowProcessor.processRow(batchTransactionId, initiatorId, row);
                outcomes.add(outcome);
                processed++;
                if (outcome.status() == PurseImportRowOutcome.RowStatus.SUCCESS) {
                    success++;
                } else {
                    failed++;
                }
                if (processed % 10 == 0 || processed == rows.size()) {
                    document.getProgress().setProcessedRows(processed);
                    document.setRows(outcomes);
                    persistDocument(importJob, document);
                }
            }

            document.getSummary().setTotalRows(rows.size());
            document.getSummary().setSuccessRows(success);
            document.getSummary().setFailedRows(failed);
            document.getProgress().setProcessedRows(processed);
            document.setRows(outcomes);

            if (failed == 0) {
                importJob.setStatus(PurseImportStatus.COMPLETED);
            } else if (success == 0) {
                importJob.setStatus(PurseImportStatus.FAILED);
            } else {
                importJob.setStatus(PurseImportStatus.PARTIAL);
            }
            finish(importJob, document);
        } catch (PurseImportException ex) {
            failImport(importJob, document, ex.getMessage());
        } catch (IOException ex) {
            failImport(importJob, document, "Failed to read import file");
        }
    }

    private void failImport(PurseImport importJob, PurseImportResultDocument document, String message) {
        document.setFatalError(message);
        importJob.setStatus(PurseImportStatus.FAILED);
        finish(importJob, document);
    }

    private void finish(PurseImport importJob, PurseImportResultDocument document) {
        importJob.setFinishedAt(Instant.now());
        persistDocument(importJob, document);
        storageService.deleteIfExists(importJob.getStoragePath());
        importJob.setStoragePath(null);
        purseImportRepository.save(importJob);
    }

    private PurseImportResultDocument readDocument(PurseImport importJob) {
        try {
            return objectMapper.readValue(importJob.getResultJson(), PurseImportResultDocument.class);
        } catch (JsonProcessingException ex) {
            PurseImportResultDocument document = new PurseImportResultDocument();
            document.setFileName(importJob.getFileName());
            document.setUploadedBy(importJob.getUploadedBy());
            return document;
        }
    }

    private void persistDocument(PurseImport importJob, PurseImportResultDocument document) {
        try {
            importJob.setResultJson(objectMapper.writeValueAsString(document));
            purseImportRepository.save(importJob);
        } catch (JsonProcessingException ex) {
            throw new PurseImportException("Failed to persist import result");
        }
    }
}
