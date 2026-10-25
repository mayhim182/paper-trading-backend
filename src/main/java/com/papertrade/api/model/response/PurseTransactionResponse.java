package com.papertrade.api.model.response;

import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PurseTransactionResponse(
        Long purseEntryId,
        Long userId,
        Long initiatorId,
        UUID transactionId,
        TransactionType transactionType,
        BigDecimal amount,
        BigDecimal balance,
        String comment,
        PurseEntryStatus status,
        Instant updatedAt) {}
