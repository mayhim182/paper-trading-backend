package com.papertrade.api.service;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.exception.AssetNotFoundException;
import com.papertrade.api.exception.DuplicateAssetIdentifierException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.model.AssetResponse;
import com.papertrade.api.model.CreateAssetRequest;
import com.papertrade.api.model.PatchAssetRequest;
import com.papertrade.api.repository.AssetRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetAuditLog assetAuditLog;

    public AssetService(AssetRepository assetRepository, AssetAuditLog assetAuditLog) {
        this.assetRepository = assetRepository;
        this.assetAuditLog = assetAuditLog;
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
