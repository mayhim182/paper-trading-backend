package com.papertrade.api.model.response;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(
        Long userId, String username, BigDecimal currentPurseBalance, BigDecimal totalInvested) {}
