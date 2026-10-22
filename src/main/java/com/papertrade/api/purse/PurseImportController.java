package com.papertrade.api.purse;

import com.papertrade.api.purse.dto.PurseImportHistoryListResponse;
import com.papertrade.api.purse.dto.PurseImportResponse;
import com.papertrade.api.security.SecurityUtils;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.papertrade.api.purse.dto.PurseImportListResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users/purse")
public class PurseImportController {

    private final PurseImportService purseImportService;

    public PurseImportController(PurseImportService purseImportService) {
        this.purseImportService = purseImportService;
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PurseImportResponse> importPurse(@RequestParam("file") MultipartFile file) {
        PurseImportResponse response = purseImportService.submitImport(file, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/imports")
    public PurseImportHistoryListResponse listImports(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return purseImportService.listImportHistory(page, size);
    }

    @GetMapping("/imports/{importId}")
    public PurseImportResponse getImport(@PathVariable UUID importId) {
        return purseImportService.getImport(importId);
    }
}
