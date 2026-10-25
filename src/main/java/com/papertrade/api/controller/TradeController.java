package com.papertrade.api.controller;

import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.trade.TradeExecutionService;
import com.papertrade.api.model.response.TradeImportHistoryListResponse;
import com.papertrade.api.model.response.TradeImportResponse;
import com.papertrade.api.service.trade.TradeImportService;
import com.papertrade.api.service.trade.TradeQueryService;
import com.papertrade.api.model.request.SubmitTradeRequest;
import com.papertrade.api.model.response.TradeListResponse;
import com.papertrade.api.model.response.TransactionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class TradeController {

    private final TradeExecutionService tradeExecutionService;
    private final TradeQueryService tradeQueryService;
    private final TradeImportService tradeImportService;

    public TradeController(
            TradeExecutionService tradeExecutionService,
            TradeQueryService tradeQueryService,
            TradeImportService tradeImportService) {
        this.tradeExecutionService = tradeExecutionService;
        this.tradeQueryService = tradeQueryService;
        this.tradeImportService = tradeImportService;
    }

    @GetMapping("/trades")
    public TradeListResponse listTrades(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return tradeQueryService.listAll(request, page, size);
    }

    @PostMapping(value = "/trades/import", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TradeImportResponse> importTrades(
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        TradeImportResponse response = tradeImportService.importCsv(file, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/trades/imports")
    public TradeImportHistoryListResponse listTradeImports(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return tradeImportService.listImportHistory(page, size);
    }

    @GetMapping("/trades/imports/{importId}")
    public TradeImportResponse getTradeImport(@PathVariable java.util.UUID importId) {
        return tradeImportService.getImport(importId);
    }

    @GetMapping("/{userId}/trades")
    public TradeListResponse listUserTrades(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return tradeQueryService.listForUser(userId, request, page, size);
    }

    @PostMapping("/{userId}/trades")
    public ResponseEntity<TransactionResponse> submitTrade(
            @PathVariable Long userId, @Valid @RequestBody SubmitTradeRequest request) {
        TransactionResponse response = tradeExecutionService.executeTrade(
                userId,
                request.assetId(),
                request.side(),
                request.quantity(),
                request.unitPrice(),
                SecurityUtils.currentUserId(),
                request.timestamp());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
