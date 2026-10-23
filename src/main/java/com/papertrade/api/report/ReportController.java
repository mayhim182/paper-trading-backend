package com.papertrade.api.report;

import com.papertrade.api.holding.dto.HoldingResponse;
import com.papertrade.api.purse.dto.PurseTransactionResponse;
import com.papertrade.api.report.dto.LeaderboardResponse;
import com.papertrade.api.trade.dto.TradeTransactionResponse;
import java.time.Instant;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public List<PurseTransactionResponse> purseReport(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return reportService.purseReport(userId, from, to);
    }

    @GetMapping("/users/{userId}/reports/transactions")
    public List<TradeTransactionResponse> transactionReport(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return reportService.transactionReport(userId, from, to);
    }

    @GetMapping("/users/{userId}/reports/holdings")
    public List<HoldingResponse> holdingsReport(@PathVariable Long userId) {
        return reportService.holdingsReport(userId);
    }

    @GetMapping("/reports/leaderboard")
    public LeaderboardResponse leaderboard(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return leaderboardService.leaderboard(page, size);
    }
}
