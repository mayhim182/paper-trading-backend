package com.papertrade.api.report;

import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import org.springframework.stereotype.Component;

@Component
public class UserPurseReportMapper {

    public PurseTransactionResponse toResponse(UserPurse entry) {
        return new PurseTransactionResponse(
                entry.getPurseEntryId(),
                entry.getUserId(),
                entry.getInitiatorId(),
                entry.getTransactionId(),
                entry.getTransactionType(),
                entry.getAmount(),
                entry.getBalance(),
                entry.getComment(),
                entry.getStatus(),
                entry.getUpdatedAt());
    }
}
