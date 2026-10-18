package com.papertrade.api.report.dto;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(
        Long userId, String username, BigDecimal currentPurseBalance, BigDecimal totalInvested) {}
