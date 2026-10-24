package com.papertrade.api.service.purse.imports;

import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.PurseTransactionType;
import com.papertrade.api.domain.User;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.purse.model.PurseImportParsedRow;
import com.papertrade.api.purse.model.PurseImportRowOutcome;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurseImportRowProcessor {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserPurseRepository userPurseRepository;

    public PurseImportRowProcessor(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            UserPurseRepository userPurseRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userPurseRepository = userPurseRepository;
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

            BigDecimal currentBalance = userPurseRepository
                    .findFirstByUserIdOrderByPurseEntryIdDesc(user.getUserId())
                    .map(UserPurse::getBalance)
                    .orElse(BigDecimal.ZERO);

            BigDecimal delta = row.transactionType() == PurseTransactionType.CASH_IN
                    ? row.amount()
                    : row.amount().negate();
            BigDecimal newBalance = currentBalance.add(delta);
            if (newBalance.signum() < 0) {
                return failed(row, user, "Insufficient purse balance");
            }

            UserPurse entry = new UserPurse();
            entry.setUserId(user.getUserId());
            entry.setInitiatorId(initiatorId);
            entry.setTransactionId(batchTransactionId);
            entry.setTransactionType(row.transactionType());
            entry.setAmount(row.amount());
            entry.setBalance(newBalance);
            entry.setComment(row.comment());
            entry.setStatus(PurseEntryStatus.POSTED);
            entry.setUpdatedAt(Instant.now());
            entry = userPurseRepository.save(entry);

            return new PurseImportRowOutcome(
                    row.lineNumber(),
                    user.getUsername(),
                    user.getUserId(),
                    PurseImportRowOutcome.RowStatus.SUCCESS,
                    entry.getPurseEntryId(),
                    newBalance,
                    null);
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
