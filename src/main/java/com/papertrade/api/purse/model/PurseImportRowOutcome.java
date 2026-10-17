package com.papertrade.api.purse.model;

import java.math.BigDecimal;

public record PurseImportRowOutcome(
        int lineNumber,
        String username,
        Long userId,
        RowStatus status,
        Long purseEntryId,
        BigDecimal newBalance,
        String error) {

    public enum RowStatus {
        SUCCESS,
        FAILED
    }
}
