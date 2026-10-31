package com.papertrade.api.service.asset;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.asset.imports.model.AssetImportResultDocument;
import com.papertrade.api.asset.query.AssetListQuery;
import com.papertrade.api.asset.query.AssetListQueryParser;
import com.papertrade.api.asset.query.AssetListQueryValidator;
import com.papertrade.api.asset.query.AssetListSortMapper;
import com.papertrade.api.asset.query.AssetSpecificationBuilder;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.AssetImport;
import com.papertrade.api.enums.AssetImportStatus;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.exception.AssetNotFoundException;
import com.papertrade.api.exception.DuplicateAssetIdentifierException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.model.response.AssetImportHistoryItemResponse;
import com.papertrade.api.model.response.AssetImportHistoryListResponse;
import com.papertrade.api.model.response.AssetImportResponse;
import com.papertrade.api.model.response.AssetListResponse;
import com.papertrade.api.model.response.AssetResponse;
import com.papertrade.api.model.request.CreateAssetRequest;
import com.papertrade.api.model.request.PatchAssetRequest;
import com.papertrade.api.repository.AssetImportRepository;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.service.asset.imports.AssetImportStorageService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssetService {

    private static final Set<String> ALLOWED_IMPORT_EXTENSIONS = Set.of(".csv", ".xls", ".xlsx");

    private final AssetRepository assetRepository;
    private final AssetImportRepository assetImportRepository;
    private final AssetAuditLog assetAuditLog;
    private final AssetSpecificationBuilder assetSpecificationBuilder;
    private final AssetListQueryParser assetListQueryParser;
    private final AssetListQueryValidator assetListQueryValidator;
    private final AssetImportStorageService importStorageService;
    private final ObjectMapper objectMapper;
    private final PaperTradeProperties properties;

    public AssetService(
            AssetRepository assetRepository,
            AssetImportRepository assetImportRepository,
            AssetAuditLog assetAuditLog,
            AssetSpecificationBuilder assetSpecificationBuilder,
            AssetListQueryParser assetListQueryParser,
            AssetListQueryValidator assetListQueryValidator,
            AssetImportStorageService importStorageService,
            ObjectMapper objectMapper,
            PaperTradeProperties properties) {
        this.assetRepository = assetRepository;
        this.assetImportRepository = assetImportRepository;
        this.assetAuditLog = assetAuditLog;
        this.assetSpecificationBuilder = assetSpecificationBuilder;
        this.assetListQueryParser = assetListQueryParser;
        this.assetListQueryValidator = assetListQueryValidator;
        this.importStorageService = importStorageService;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Transactional
    public AssetResponse create(CreateAssetRequest request, Long createdByAdminId) {
        String assetIdentifierSymbol = request.assetIdentifierSymbol().trim();
        String assetName = request.assetName().trim();

        if (assetRepository.existsByAssetIdentifierSymbol(assetIdentifierSymbol)) {
            assetAuditLog.creationRejected(assetIdentifierSymbol, "identifier_taken");
            throw new DuplicateAssetIdentifierException(assetIdentifierSymbol);
        }

        Asset asset = new Asset();
        asset.setAssetIdentifierSymbol(assetIdentifierSymbol);
        asset.setAssetName(assetName);
        asset.setAssetType(request.assetType());
        AssetStatus status = request.status() != null ? request.status() : AssetStatus.ACTIVE;
        asset.setAssetStatus(status);
        if (request.assetPrice() != null) {
            asset.updatePrice(request.assetPrice(), Instant.now());
        }
        asset = assetRepository.save(asset);

        assetAuditLog.assetCreated(asset.getAssetId(), assetIdentifierSymbol, asset.getAssetType(), createdByAdminId);

        return toResponse(asset);
    }

    @Transactional(readOnly = true)
    public AssetListResponse listAssets(HttpServletRequest request, int page, int size, Long requestedByAdminId) {
        AssetListQuery query = assetListQueryParser.parse(request, page, size);

        assetListQueryValidator.validate(query);

        Specification<Asset> specification = assetSpecificationBuilder.build(query);
        Pageable pageable = PageRequest.of(query.page(), query.size(), AssetListSortMapper.toSort(query.sorts()));
        Page<Asset> pageResult = assetRepository.findAll(specification, pageable);

        assetAuditLog.assetsListed(requestedByAdminId, query.page(), query.size(), pageResult.getTotalElements(), query.filters().size());

        List<AssetResponse> content = pageResult.getContent().stream().map(AssetService::toResponse).toList();

        return new AssetListResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AssetResponse getById(Long assetId, Long requestedByAdminId) {
        Asset asset = assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
        assetAuditLog.assetViewed(assetId, requestedByAdminId);
        return toResponse(asset);
    }

    @Transactional
    public AssetResponse patch(Long assetId, PatchAssetRequest request, Long updatedByAdminId) {
        if (!request.hasAnyUpdate()) {
            throw new EmptyPatchRequestException();
        }

        Asset asset = assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));

        List<String> updatedFields = new ArrayList<>();
        if (request.status() != null) {
            asset.setAssetStatus(request.status());
            updatedFields.add("status");
        }
        if (request.assetPrice() != null) {
            // The timestamp moves even if the value is unchanged: it records when the price was last confirmed.
            asset.updatePrice(request.assetPrice(), Instant.now());
            updatedFields.add("assetPrice");
        }

        asset = assetRepository.save(asset);
        assetAuditLog.assetUpdated(assetId, updatedByAdminId, String.join(",", updatedFields));

        return toResponse(asset);
    }

    @Transactional
    public AssetImportResponse submitImport(MultipartFile file, Long uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new AssetImportException("File is required");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !hasAllowedImportExtension(originalName)) {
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
            importJob.setStoragePath(importStorageService.store(importId, file).toString());
        } catch (IOException ex) {
            throw new AssetImportException("Failed to store upload");
        }

        assetImportRepository.save(importJob);
        return toImportResponse(importJob, document);
    }

    @Transactional(readOnly = true)
    public AssetImportResponse getImport(UUID importId) {
        AssetImport importJob = assetImportRepository
                .findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        return toImportResponse(importJob, readImportDocument(importJob));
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
                .map(job -> toImportHistoryItem(job, readImportDocument(job)))
                .toList();
        return new AssetImportHistoryListResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    private static boolean hasAllowedImportExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return ALLOWED_IMPORT_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    private static AssetImportHistoryItemResponse toImportHistoryItem(AssetImport importJob, AssetImportResultDocument document) {
        return new AssetImportHistoryItemResponse(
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

    private AssetImportResponse toImportResponse(AssetImport importJob, AssetImportResultDocument document) {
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

    private AssetImportResultDocument readImportDocument(AssetImport importJob) {
        try {
            return objectMapper.readValue(importJob.getResultJson(), AssetImportResultDocument.class);
        } catch (JsonProcessingException ex) {
            return new AssetImportResultDocument();
        }
    }

    private static AssetResponse toResponse(Asset asset) {
        return new AssetResponse(
                asset.getAssetId(),
                asset.getAssetIdentifierSymbol(),
                asset.getAssetName(),
                asset.getAssetType(),
                asset.getAssetStatus(),
                asset.getAssetPrice(),
                asset.getPriceUpdatedAt());
    }
}
