package com.papertrade.api.controller;

import com.papertrade.api.model.AssetResponse;
import com.papertrade.api.model.CreateAssetRequest;
import com.papertrade.api.model.PatchAssetRequest;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.AssetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

    @GetMapping("/{assetId}")
    public AssetResponse getById(@PathVariable Long assetId) {
        Long adminUserId = SecurityUtils.currentUserId();
        return assetService.getById(assetId, adminUserId);
    }

    @PostMapping
    public ResponseEntity<AssetResponse> create(@Valid @RequestBody CreateAssetRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        AssetResponse response = assetService.create(request, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{assetId}")
    public AssetResponse patch(@PathVariable Long assetId, @Valid @RequestBody PatchAssetRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        return assetService.patch(assetId, request, adminUserId);
    }
}
