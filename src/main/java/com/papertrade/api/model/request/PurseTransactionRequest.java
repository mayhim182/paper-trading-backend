package com.papertrade.api.model.request;

import com.papertrade.api.enums.PurseTransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PurseTransactionRequest(
        @NotNull
        Long userId,

        @NotNull
        PurseTransactionType transactionType,

        @NotNull
        @DecimalMin("0.000001")
        BigDecimal amount,

        @Size(max = 500)
        String comment
) {}
