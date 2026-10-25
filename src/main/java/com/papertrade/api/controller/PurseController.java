package com.papertrade.api.controller;

import com.papertrade.api.model.request.PurseTransactionRequest;
import com.papertrade.api.model.response.PurseBalanceListResponse;
import com.papertrade.api.model.response.PurseImportHistoryListResponse;
import com.papertrade.api.model.response.PurseImportResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.purse.UserPurseService;
import com.papertrade.api.service.purse.imports.PurseImportService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users/purse")
public class PurseController {

    private final PurseImportService purseImportService;
    private final UserPurseService userPurseService;

    public PurseController(PurseImportService purseImportService, UserPurseService userPurseService) {
        this.purseImportService = purseImportService;
        this.userPurseService = userPurseService;
    }

    @GetMapping
    public PurseBalanceListResponse listBalances(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return userPurseService.listBalances(request, page, size);
    }

    @PostMapping
    public ResponseEntity<PurseTransactionResponse> postTransaction(@Valid @RequestBody PurseTransactionRequest request) {
        PurseTransactionResponse response = userPurseService.postTransaction(request, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
