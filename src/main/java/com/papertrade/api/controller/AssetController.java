package com.papertrade.api.controller;

import com.papertrade.api.model.response.AssetImportHistoryListResponse;
import com.papertrade.api.model.response.AssetImportResponse;
import com.papertrade.api.model.response.AssetListResponse;
import com.papertrade.api.model.response.AssetResponse;
import com.papertrade.api.model.request.CreateAssetRequest;
import com.papertrade.api.model.request.PatchAssetRequest;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.asset.AssetExportService;
import com.papertrade.api.service.asset.AssetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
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
    private final AssetExportService assetExportService;

    public AssetController(AssetService assetService, AssetExportService assetExportService) {
        this.assetService = assetService;
        this.assetExportService = assetExportService;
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
        AssetImportResponse response = assetService.submitImport(file, adminUserId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /** Whole catalog in the import file layout, for download → edit → re-upload. */
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportAssets(@RequestParam(defaultValue = "xlsx") String format) {
        AssetExportService.Format exportFormat = AssetExportService.Format.parse(format);
        byte[] content = assetExportService.export(exportFormat, SecurityUtils.currentUserId());
        String fileName = "assets-" + LocalDate.now(ZoneOffset.UTC) + "." + exportFormat.extension();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(exportFormat.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .body(content);
    }

    @GetMapping("/imports")
    public AssetImportHistoryListResponse listImports(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Long adminUserId = SecurityUtils.currentUserId();
        return assetService.listImportHistory(page, size, adminUserId);
    }

    @GetMapping("/imports/{importId}")
    public AssetImportResponse getImport(@PathVariable UUID importId) {
        return assetService.getImport(importId);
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
