package com.papertrade.api.service.purse.imports;

import com.papertrade.api.domain.User;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.purse.model.PurseImportParsedRow;
import com.papertrade.api.purse.model.PurseImportRowOutcome;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.service.purse.UserPurseService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PurseImportRowProcessor {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserPurseService userPurseService;

    public PurseImportRowProcessor(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            UserPurseService userPurseService) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userPurseService = userPurseService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PurseImportRowOutcome processRow(
            UUID batchTransactionId, Long initiatorId, PurseImportParsedRow row) {
        try {
            User user = resolveUser(row);
            UserStatus status = userProfileRepository
                    .findByUser_UserId(user.getUserId())
                    .map(profile -> profile.getStatus())
                    .orElse(UserStatus.inactive);
            if (status != UserStatus.active) {
                return failed(row, user, "User is not active");
            }

            var entry = userPurseService.applyLedgerEntry(
                    user.getUserId(),
                    initiatorId,
                    batchTransactionId,
                    row.transactionType(),
                    row.amount(),
                    row.comment());

            return new PurseImportRowOutcome(
                    row.lineNumber(),
                    user.getUsername(),
                    user.getUserId(),
                    PurseImportRowOutcome.RowStatus.SUCCESS,
                    entry.purseEntryId(),
                    entry.balance(),
                    null);
        } catch (ResponseStatusException ex) {
            String message = ex.getReason() != null ? ex.getReason() : "Row processing failed";
            return new PurseImportRowOutcome(
                    row.lineNumber(),
                    row.username(),
                    row.userId(),
                    PurseImportRowOutcome.RowStatus.FAILED,
                    null,
                    null,
                    message);
        } catch (Exception ex) {
            return new PurseImportRowOutcome(
                    row.lineNumber(),
                    row.username(),
                    row.userId(),
                    PurseImportRowOutcome.RowStatus.FAILED,
                    null,
                    null,
                    ex.getMessage() != null ? ex.getMessage() : "Row processing failed");
        }
    }

    private User resolveUser(PurseImportParsedRow row) {
        if (row.userId() != null) {
            return userRepository
                    .findById(row.userId())
                    .orElseThrow(() -> new PurseImportException("User not found: id " + row.userId()));
        }
        return userRepository
                .findByUsername(row.username())
                .orElseThrow(() -> new PurseImportException("User not found: " + row.username()));
    }

    private PurseImportRowOutcome failed(PurseImportParsedRow row, User user, String message) {
        return new PurseImportRowOutcome(
                row.lineNumber(),
                user.getUsername(),
                user.getUserId(),
                PurseImportRowOutcome.RowStatus.FAILED,
                null,
                null,
                message);
    }
}
