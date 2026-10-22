package com.papertrade.api.controller;

import com.papertrade.api.asset.imports.AssetImportService;
import com.papertrade.api.model.AssetImportHistoryListResponse;
import com.papertrade.api.model.AssetImportResponse;
import com.papertrade.api.model.AssetListResponse;
import com.papertrade.api.model.AssetResponse;
import com.papertrade.api.model.CreateAssetRequest;
import com.papertrade.api.model.PatchAssetRequest;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.AssetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/assets")
public class AssetController {

    private final AssetService assetService;
    private final AssetImportService assetImportService;

    public AssetController(AssetService assetService, AssetImportService assetImportService) {
        this.assetService = assetService;
        this.assetImportService = assetImportService;
    }

    @GetMapping
    public AssetListResponse listAssets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        return assetService.listAssets(request, page, size, adminUserId);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssetImportResponse> importAssets(@RequestParam("file") MultipartFile file) {
        Long adminUserId = SecurityUtils.currentUserId();
        AssetImportResponse response = assetImportService.submitImport(file, adminUserId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/imports")
    public AssetImportHistoryListResponse listImports(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Long adminUserId = SecurityUtils.currentUserId();
        return assetImportService.listImportHistory(page, size, adminUserId);
    }

    @GetMapping("/imports/{importId}")
    public AssetImportResponse getImport(@PathVariable UUID importId) {
        return assetImportService.getImport(importId);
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
