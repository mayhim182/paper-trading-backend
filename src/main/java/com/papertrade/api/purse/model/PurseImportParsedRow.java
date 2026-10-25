package com.papertrade.api.purse.model;

import com.papertrade.api.enums.TransactionType;
import java.math.BigDecimal;

public record PurseImportParsedRow(
        int lineNumber,
        Long userId,
        String username,
        TransactionType transactionType,
        BigDecimal amount,
        String comment) {}
