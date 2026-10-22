package com.papertrade.api.service;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.exception.AssetNotFoundException;
import com.papertrade.api.exception.DuplicateAssetIdentifierException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.asset.query.AssetListQuery;
import com.papertrade.api.asset.query.AssetListQueryParser;
import com.papertrade.api.asset.query.AssetListQueryValidator;
import com.papertrade.api.asset.query.AssetListSortMapper;
import com.papertrade.api.asset.query.AssetSpecificationBuilder;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.model.AssetListResponse;
import com.papertrade.api.model.AssetResponse;
import com.papertrade.api.model.CreateAssetRequest;
import com.papertrade.api.model.PatchAssetRequest;
import com.papertrade.api.repository.AssetRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetAuditLog assetAuditLog;
    private final AssetSpecificationBuilder assetSpecificationBuilder;
    private final AssetListQueryParser assetListQueryParser;
    private final AssetListQueryValidator assetListQueryValidator;

    public AssetService(
            AssetRepository assetRepository,
            AssetAuditLog assetAuditLog,
            AssetSpecificationBuilder assetSpecificationBuilder,
            AssetListQueryParser assetListQueryParser,
            AssetListQueryValidator assetListQueryValidator) {
        this.assetRepository = assetRepository;
        this.assetAuditLog = assetAuditLog;
        this.assetSpecificationBuilder = assetSpecificationBuilder;
        this.assetListQueryParser = assetListQueryParser;
        this.assetListQueryValidator = assetListQueryValidator;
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
        asset.setAssetPrice(request.assetPrice());
        AssetStatus status = request.status() != null ? request.status() : AssetStatus.ACTIVE;
        asset.setAssetStatus(status);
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
        if (request.assetPrice() != null) {
            asset.setAssetPrice(request.assetPrice());
            updatedFields.add("assetPrice");
        }
        if (request.status() != null) {
            asset.setAssetStatus(request.status());
            updatedFields.add("status");
        }

        asset = assetRepository.save(asset);
        assetAuditLog.assetUpdated(assetId, updatedByAdminId, String.join(",", updatedFields));

        return toResponse(asset);
    }

    private static AssetResponse toResponse(Asset asset) {
        return new AssetResponse(
                asset.getAssetId(),
                asset.getAssetIdentifierSymbol(),
                asset.getAssetName(),
                asset.getAssetType(),
                asset.getAssetPrice(),
                asset.getAssetStatus());
    }
}
