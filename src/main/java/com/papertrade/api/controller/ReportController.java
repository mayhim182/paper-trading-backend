package com.papertrade.api.controller;

import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.LeaderboardResponse;
import com.papertrade.api.model.response.PagedListResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.model.response.TransactionResponse;
import com.papertrade.api.service.LeaderboardService;
import com.papertrade.api.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    private final ReportService reportService;
    private final LeaderboardService leaderboardService;

    public ReportController(ReportService reportService, LeaderboardService leaderboardService) {
        this.reportService = reportService;
        this.leaderboardService = leaderboardService;
    }

    @GetMapping("/users/{userId}/reports/purse")
    public PagedListResponse<PurseTransactionResponse> purseReport(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportService.purseReport(userId, from, to, page, size);
    }

    @GetMapping("/users/{userId}/reports/transactions")
    public PagedListResponse<TransactionResponse> transactionReport(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportService.transactionReport(userId, from, to, page, size);
    }

    @GetMapping("/users/{userId}/reports/realised-pnl")
    public PagedListResponse<TransactionResponse> realisedPnlReport(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportService.realisedPnlReport(userId, from, to, page, size);
    }

    @GetMapping("/users/{userId}/reports/holdings")
    public PagedListResponse<HoldingResponse> holdingsReport(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return reportService.holdingsReport(userId, request, page, size);
    }

    @GetMapping("/reports/leaderboard")
    public LeaderboardResponse leaderboard(
            @RequestParam(defaultValue = "realisedProfit") String metric,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return leaderboardService.leaderboard(metric, from, to, page, size);
    }
}
