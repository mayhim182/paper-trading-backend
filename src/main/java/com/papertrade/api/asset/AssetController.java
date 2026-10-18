package com.papertrade.api.asset;

import com.papertrade.api.asset.dto.AssetResponse;
import com.papertrade.api.asset.dto.AssetSyncRequest;
import com.papertrade.api.asset.dto.CorporateActionRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public List<AssetResponse> listAssets() {
        return assetService.listAssets();
    }

    @GetMapping("/{assetId}")
    public AssetResponse getAsset(@PathVariable Long assetId) {
        return assetService.getAsset(assetId);
    }

    @PostMapping("/sync")
    public List<AssetResponse> syncAssets(@Valid @RequestBody AssetSyncRequest request) {
        return assetService.syncAssets(request);
    }

    @PostMapping("/corporate-actions")
    public Map<String, Integer> corporateAction(@Valid @RequestBody CorporateActionRequest request) {
        int updated = assetService.applyCorporateAction(request);
        return Map.of("holdingsUpdated", updated);
    }
}
