package com.papertrade.api.asset.imports;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.model.AssetImportHistoryItem;
import com.papertrade.api.model.AssetImportHistoryListResponse;
import com.papertrade.api.model.AssetImportResponse;
import com.papertrade.api.asset.imports.model.AssetImportResultDocument;
import com.papertrade.api.domain.AssetImport;
import com.papertrade.api.enums.AssetImportStatus;
import com.papertrade.api.repository.AssetImportRepository;
import java.io.IOException;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssetImportService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".csv", ".xls", ".xlsx");

    private final AssetImportRepository assetImportRepository;
    private final AssetImportStorageService storageService;
    private final ObjectMapper objectMapper;
    private final PaperTradeProperties properties;
    private final AssetAuditLog assetAuditLog;

    public AssetImportService(
            AssetImportRepository assetImportRepository,
            AssetImportStorageService storageService,
            ObjectMapper objectMapper,
            PaperTradeProperties properties,
            AssetAuditLog assetAuditLog) {
        this.assetImportRepository = assetImportRepository;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.assetAuditLog = assetAuditLog;
    }

    @Transactional
    public AssetImportResponse submitImport(MultipartFile file, Long uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new AssetImportException("File is required");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !hasAllowedExtension(originalName)) {
            throw new AssetImportException("Only CSV, XLS, and XLSX files are supported");
        }

        UUID importId = UUID.randomUUID();
        AssetImport importJob = new AssetImport();
        importJob.setImportId(importId);
        importJob.setStatus(AssetImportStatus.QUEUED);
        importJob.setUploadedBy(uploadedBy);
        importJob.setFileName(originalName);
        importJob.setCreatedAt(Instant.now());

        AssetImportResultDocument document = new AssetImportResultDocument();
        document.setFileName(originalName);
        document.setUploadedBy(uploadedBy);
        try {
            importJob.setResultJson(objectMapper.writeValueAsString(document));
        } catch (JsonProcessingException ex) {
            throw new AssetImportException("Failed to initialize import");
        }

        try {
            importJob.setStoragePath(storageService.store(importId, file).toString());
        } catch (IOException ex) {
            throw new AssetImportException("Failed to store upload");
        }

        assetImportRepository.save(importJob);
        return toResponse(importJob, document);
    }

    @Transactional(readOnly = true)
    public AssetImportResponse getImport(UUID importId) {
        AssetImport importJob = assetImportRepository
                .findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        return toResponse(importJob, readDocument(importJob));
    }

    @Transactional(readOnly = true)
    public AssetImportHistoryListResponse listImportHistory(int page, int size, Long requestedByAdminId) {
        int maxPageSize = properties.getAssetList().getMaxPageSize();
        if (page < 0) {
            throw new InvalidAssetListQueryException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > maxPageSize) {
            throw new InvalidAssetListQueryException("Page size must be between 1 and " + maxPageSize);
        }

        var pageResult = assetImportRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        assetAuditLog.assetImportsListed(requestedByAdminId, page, size, pageResult.getTotalElements());

        var content = pageResult.getContent().stream()
                .map(job -> toHistoryItem(job, readDocument(job)))
                .toList();
        return new AssetImportHistoryListResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    private static boolean hasAllowedExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    private static AssetImportHistoryItem toHistoryItem(AssetImport importJob, AssetImportResultDocument document) {
        return new AssetImportHistoryItem(
                importJob.getImportId(),
                importJob.getStatus(),
                importJob.getFileName(),
                importJob.getUploadedBy(),
                importJob.getCreatedAt(),
                importJob.getStartedAt(),
                importJob.getFinishedAt(),
                document.getFatalError(),
                document.getProgress(),
                document.getSummary());
    }

    private AssetImportResponse toResponse(AssetImport importJob, AssetImportResultDocument document) {
        return new AssetImportResponse(
                importJob.getImportId(),
                importJob.getStatus(),
                importJob.getFileName(),
                importJob.getUploadedBy(),
                importJob.getCreatedAt(),
                importJob.getStartedAt(),
                importJob.getFinishedAt(),
                document.getFatalError(),
                document.getProgress(),
                document.getSummary(),
                document.getRows());
    }

    private AssetImportResultDocument readDocument(AssetImport importJob) {
        try {
            return objectMapper.readValue(importJob.getResultJson(), AssetImportResultDocument.class);
        } catch (JsonProcessingException ex) {
            return new AssetImportResultDocument();
        }
    }
}
