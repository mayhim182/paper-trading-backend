package com.papertrade.api.purse;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.domain.PurseImport;
import com.papertrade.api.domain.PurseImportStatus;
import com.papertrade.api.purse.dto.PurseImportListResponse;
import com.papertrade.api.purse.dto.PurseImportResponse;
import com.papertrade.api.purse.dto.PurseImportSummaryResponse;
import com.papertrade.api.purse.model.PurseImportResultDocument;
import com.papertrade.api.repository.PurseImportRepository;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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

    public PurseImportService(
            PurseImportRepository purseImportRepository,
            PurseImportStorageService storageService,
            ObjectMapper objectMapper) {
        this.purseImportRepository = purseImportRepository;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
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
