package com.papertrade.api.service.asset.imports;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.asset.imports.AssetImportFileParser;
import com.papertrade.api.asset.imports.model.AssetImportRawRow;
import com.papertrade.api.asset.imports.model.AssetImportResultDocument;
import com.papertrade.api.asset.imports.model.AssetImportRowOutcome;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.AssetImport;
import com.papertrade.api.enums.AssetImportStatus;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.repository.AssetImportRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetImportWorker {

    private static final Logger log = LoggerFactory.getLogger(AssetImportWorker.class);

    private final AssetImportRepository assetImportRepository;
    private final AssetImportFileParser fileParser;
    private final AssetImportRowProcessor rowProcessor;
    private final AssetImportStorageService storageService;
    private final ObjectMapper objectMapper;
    private final int maxRows;

    public AssetImportWorker(
            AssetImportRepository assetImportRepository,
            AssetImportFileParser fileParser,
            AssetImportRowProcessor rowProcessor,
            AssetImportStorageService storageService,
            ObjectMapper objectMapper,
            PaperTradeProperties properties) {
        this.assetImportRepository = assetImportRepository;
        this.fileParser = fileParser;
        this.rowProcessor = rowProcessor;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
        this.maxRows = properties.getAssetImport().getMaxRows();
    }

    @Transactional
    public void processImport(UUID importId) {
        AssetImport importJob = assetImportRepository
                .findById(importId)
                .orElseThrow(() -> new AssetImportException("Import not found: " + importId));

        if (importJob.getStatus() != AssetImportStatus.QUEUED
                && importJob.getStatus() != AssetImportStatus.PROCESSING) {
            return;
        }

        if (importJob.getStatus() == AssetImportStatus.QUEUED) {
            importJob.setStatus(AssetImportStatus.PROCESSING);
            importJob.setStartedAt(Instant.now());
            assetImportRepository.save(importJob);
        }

        AssetImportResultDocument document = readDocument(importJob);

        try {
            List<AssetImportRawRow> rows = fileParser.parse(Path.of(importJob.getStoragePath()));
            if (rows.size() > maxRows) {
                failImport(importJob, document, "File exceeds maximum of " + maxRows + " rows");
                return;
            }

            document.getProgress().setTotalRows(rows.size());
            persistDocument(importJob, document);

            Set<String> seenSymbols = new HashSet<>();
            List<AssetImportRowOutcome> outcomes = new ArrayList<>();
            int processed = 0;
            int success = 0;
            int failed = 0;

            for (AssetImportRawRow row : rows) {
                AssetImportRowOutcome outcome = processWithDuplicateCheck(row, seenSymbols);
                outcomes.add(outcome);
                processed++;
                if (outcome.rowStatus() == AssetImportRowOutcome.RowStatus.FAILED) {
                    failed++;
                } else {
                    success++;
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
                importJob.setStatus(AssetImportStatus.COMPLETED);
            } else if (success == 0) {
                importJob.setStatus(AssetImportStatus.FAILED);
            } else {
                importJob.setStatus(AssetImportStatus.PARTIAL);
            }
            finish(importJob, document);
        } catch (AssetImportException ex) {
            failImport(importJob, document, ex.getMessage());
        } catch (IOException ex) {
            failImport(importJob, document, "Failed to read import file");
        } catch (Throwable ex) {
            log.error("Asset import {} failed unexpectedly", importId, ex);
            failImport(importJob, document, fatalErrorMessage(ex));
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markImportFailed(UUID importId, String message) {
        AssetImport importJob = assetImportRepository.findById(importId).orElse(null);
        if (importJob == null) {
            return;
        }
        if (importJob.getStatus() != AssetImportStatus.QUEUED
                && importJob.getStatus() != AssetImportStatus.PROCESSING) {
            return;
        }
        AssetImportResultDocument document = readDocument(importJob);
        failImport(importJob, document, message);
    }

    private static String fatalErrorMessage(Throwable ex) {
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            return ex.getMessage();
        }
        return "Import failed unexpectedly";
    }

    private AssetImportRowOutcome processWithDuplicateCheck(AssetImportRawRow row, Set<String> seenSymbols) {
        String symbol = row.assetIdentifierSymbol() == null
                ? ""
                : row.assetIdentifierSymbol().trim();
        if (symbol.isEmpty()) {
            return duplicateOrFailed(row, "asset_identifier_symbol is required");
        }
        if (!seenSymbols.add(symbol)) {
            return duplicateOrFailed(row, "Duplicate asset_identifier_symbol in file; first row wins");
        }
        return rowProcessor.processRow(row);
    }

    private static AssetImportRowOutcome duplicateOrFailed(AssetImportRawRow row, String message) {
        return new AssetImportRowOutcome(
                row.lineNumber(),
                row.assetIdentifierSymbol(),
                row.assetName(),
                row.assetType(),
                row.assetPrice(),
                row.status(),
                AssetImportRowOutcome.RowStatus.FAILED,
                null,
                message);
    }

    private void failImport(AssetImport importJob, AssetImportResultDocument document, String message) {
        document.setFatalError(message);
        importJob.setStatus(AssetImportStatus.FAILED);
        finish(importJob, document);
    }

    private void finish(AssetImport importJob, AssetImportResultDocument document) {
        importJob.setFinishedAt(Instant.now());
        persistDocument(importJob, document);
        storageService.deleteIfExists(importJob.getStoragePath());
        importJob.setStoragePath(null);
        assetImportRepository.save(importJob);
    }

    private AssetImportResultDocument readDocument(AssetImport importJob) {
        try {
            return objectMapper.readValue(importJob.getResultJson(), AssetImportResultDocument.class);
        } catch (JsonProcessingException ex) {
            AssetImportResultDocument document = new AssetImportResultDocument();
            document.setFileName(importJob.getFileName());
            document.setUploadedBy(importJob.getUploadedBy());
            return document;
        }
    }

    private void persistDocument(AssetImport importJob, AssetImportResultDocument document) {
        try {
            importJob.setResultJson(objectMapper.writeValueAsString(document));
            assetImportRepository.save(importJob);
        } catch (JsonProcessingException ex) {
            throw new AssetImportException("Failed to persist import result");
        }
    }
}
