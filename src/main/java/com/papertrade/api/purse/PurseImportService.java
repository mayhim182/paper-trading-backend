package com.papertrade.api.purse;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.PurseImport;
import com.papertrade.api.domain.PurseImportStatus;
import com.papertrade.api.exception.InvalidUserListQueryException;
import com.papertrade.api.purse.dto.PurseImportHistoryItem;
import com.papertrade.api.purse.dto.PurseImportHistoryListResponse;
import com.papertrade.api.purse.dto.PurseImportResponse;
import com.papertrade.api.purse.dto.PurseImportSummaryResponse;
import com.papertrade.api.purse.model.PurseImportResultDocument;
import com.papertrade.api.repository.PurseImportRepository;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PurseImportService {

    private final PurseImportRepository purseImportRepository;
    private final PurseImportStorageService storageService;
    private final ObjectMapper objectMapper;
    private final PaperTradeProperties properties;

    public PurseImportService(
            PurseImportRepository purseImportRepository,
            PurseImportStorageService storageService,
            ObjectMapper objectMapper,
            PaperTradeProperties properties) {
        this.purseImportRepository = purseImportRepository;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Transactional
    public PurseImportResponse submitImport(MultipartFile file, Long uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new PurseImportException("File is required");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !(originalName.toLowerCase().endsWith(".csv"))) {
            throw new PurseImportException("Only CSV files are supported");
        }

        UUID importId = UUID.randomUUID();
        PurseImport importJob = new PurseImport();
        importJob.setImportId(importId);
        importJob.setStatus(PurseImportStatus.QUEUED);
        importJob.setUploadedBy(uploadedBy);
        importJob.setFileName(originalName);
        importJob.setCreatedAt(Instant.now());

        PurseImportResultDocument document = new PurseImportResultDocument();
        document.setFileName(originalName);
        document.setUploadedBy(uploadedBy);
        try {
            importJob.setResultJson(objectMapper.writeValueAsString(document));
        } catch (JsonProcessingException ex) {
            throw new PurseImportException("Failed to initialize import");
        }

        try {
            importJob.setStoragePath(storageService.store(importId, file).toString());
        } catch (IOException ex) {
            throw new PurseImportException("Failed to store upload");
        }

        purseImportRepository.save(importJob);
        return toResponse(importJob, document);
    }

    @Transactional(readOnly = true)
    public PurseImportListResponse listImports(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<PurseImport> result = purseImportRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, safeSize));
        List<PurseImportSummaryResponse> content = result.getContent().stream()
                .map(job -> new PurseImportSummaryResponse(
                        job.getImportId(),
                        job.getStatus(),
                        job.getFileName(),
                        job.getUploadedBy(),
                        job.getCreatedAt(),
                        job.getFinishedAt()))
                .toList();
        return new PurseImportListResponse(
                content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PurseImportResponse getImport(UUID importId) {
        PurseImport importJob = purseImportRepository
                .findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        return toResponse(importJob, readDocument(importJob));
    }

    @Transactional(readOnly = true)
    public PurseImportHistoryListResponse listImportHistory(int page, int size) {
        int maxPageSize = properties.getUserList().getMaxPageSize();
        if (page < 0) {
            throw new InvalidUserListQueryException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > maxPageSize) {
            throw new InvalidUserListQueryException("Page size must be between 1 and " + maxPageSize);
        }

        var pageResult = purseImportRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        var content = pageResult.getContent().stream()
                .map(job -> toHistoryItem(job, readDocument(job)))
                .toList();
        return new PurseImportHistoryListResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    private static PurseImportHistoryItem toHistoryItem(PurseImport importJob, PurseImportResultDocument document) {
        return new PurseImportHistoryItem(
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

    private PurseImportResponse toResponse(PurseImport importJob, PurseImportResultDocument document) {
        return new PurseImportResponse(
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

    private PurseImportResultDocument readDocument(PurseImport importJob) {
        try {
            return objectMapper.readValue(importJob.getResultJson(), PurseImportResultDocument.class);
        } catch (JsonProcessingException ex) {
            return new PurseImportResultDocument();
        }
    }
}
