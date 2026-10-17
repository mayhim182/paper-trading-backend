package com.papertrade.api.purse.model;

import com.papertrade.api.enums.PurseTransactionType;
import java.math.BigDecimal;

public record PurseImportParsedRow(
        int lineNumber,
        Long userId,
        String username,
        PurseTransactionType transactionType,
        BigDecimal amount,
        String comment) {}
