package com.papertrade.api.model.response;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(int rank, Long userId, String username, BigDecimal value) {}
