package com.papertrade.api.asset;

import com.papertrade.api.asset.dto.AssetResponse;
import com.papertrade.api.asset.dto.AssetSyncRequest;
import com.papertrade.api.asset.dto.CorporateActionRequest;
import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.UserHoldingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final UserHoldingRepository userHoldingRepository;

    public AssetService(AssetRepository assetRepository, UserHoldingRepository userHoldingRepository) {
        this.assetRepository = assetRepository;
        this.userHoldingRepository = userHoldingRepository;
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listAssets() {
        return assetRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AssetResponse getAsset(Long assetId) {
        return toResponse(requireAsset(assetId));
    }

    @Transactional
    public List<AssetResponse> syncAssets(AssetSyncRequest request) {
        List<AssetResponse> synced = new ArrayList<>();
        for (String rawName : request.assetNames()) {
            String name = rawName.trim();
            if (name.isEmpty()) {
                continue;
            }
            Asset asset = assetRepository
                    .findByAssetNameIgnoreCase(name)
                    .orElseGet(() -> {
                        Asset created = new Asset();
                        created.setAssetName(name);
                        return assetRepository.save(created);
                    });
            synced.add(toResponse(asset));
        }
        return synced;
    }

    @Transactional
    public int applyCorporateAction(CorporateActionRequest request) {
        requireAsset(request.assetId());
        BigDecimal ratio =
                request.ratioNumerator().divide(request.ratioDenominator(), 6, RoundingMode.HALF_UP);
        List<UserHolding> holdings = userHoldingRepository.findById_AssetId(request.assetId());
        Instant now = Instant.now();
        for (UserHolding holding : holdings) {
            holding.setQuantity(holding.getQuantity().multiply(ratio));
            holding.setUpdatedAt(now);
            userHoldingRepository.save(holding);
        }
        return holdings.size();
    }

    private Asset requireAsset(Long assetId) {
        return assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
    }

    private AssetResponse toResponse(Asset asset) {
        return new AssetResponse(asset.getAssetId(), asset.getAssetName());
    }
}
