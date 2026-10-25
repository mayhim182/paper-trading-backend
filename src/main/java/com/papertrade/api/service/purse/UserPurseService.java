package com.papertrade.api.service.purse;

import com.papertrade.api.domain.TradeTransaction;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.PurseTransactionType;
import com.papertrade.api.enums.TradeTransactionType;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.model.request.PurseTransactionRequest;
import com.papertrade.api.model.response.PurseBalanceListItemResponse;
import com.papertrade.api.model.response.PurseBalanceListResponse;
import com.papertrade.api.model.response.PurseSummaryResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.purse.query.PurseBalanceListQuery;
import com.papertrade.api.purse.query.PurseBalanceListQueryParser;
import com.papertrade.api.purse.query.PurseBalanceListQueryValidator;
import com.papertrade.api.purse.query.PurseBalanceQueryExecutor;
import com.papertrade.api.repository.TradeTransactionRepository;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserPurseService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserPurseRepository userPurseRepository;
    private final TradeTransactionRepository tradeTransactionRepository;
    private final PurseBalanceListQueryParser purseBalanceListQueryParser;
    private final PurseBalanceListQueryValidator purseBalanceListQueryValidator;
    private final PurseBalanceQueryExecutor purseBalanceQueryExecutor;

    public UserPurseService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            UserPurseRepository userPurseRepository,
            TradeTransactionRepository tradeTransactionRepository,
            PurseBalanceListQueryParser purseBalanceListQueryParser,
            PurseBalanceListQueryValidator purseBalanceListQueryValidator,
            PurseBalanceQueryExecutor purseBalanceQueryExecutor) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userPurseRepository = userPurseRepository;
        this.tradeTransactionRepository = tradeTransactionRepository;
        this.purseBalanceListQueryParser = purseBalanceListQueryParser;
        this.purseBalanceListQueryValidator = purseBalanceListQueryValidator;
        this.purseBalanceQueryExecutor = purseBalanceQueryExecutor;
    }

    @Transactional
    public PurseTransactionResponse postTransaction(PurseTransactionRequest request, Long initiatorId) {
        if (request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }
        return applyLedgerEntry(
                request.userId(),
                initiatorId,
                UUID.randomUUID(),
                request.transactionType(),
                request.amount(),
                request.comment());
    }

    @Transactional
    public PurseTransactionResponse applyLedgerEntry(
            Long userId,
            Long initiatorId,
            UUID transactionId,
            PurseTransactionType transactionType,
            BigDecimal amount,
            String comment) {
        User user = requireUser(userId);
        UserStatus status = userProfileRepository
                .findByUser_UserId(user.getUserId())
                .map(profile -> profile.getStatus())
                .orElse(UserStatus.inactive);
        if (status != UserStatus.active) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not active");
        }

        BigDecimal currentBalance = userPurseRepository
                .findFirstByUserIdOrderByPurseEntryIdDesc(user.getUserId())
                .map(UserPurse::getBalance)
                .orElse(BigDecimal.ZERO);

        BigDecimal delta = transactionType == PurseTransactionType.CASH_IN ? amount : amount.negate();
        BigDecimal newBalance = currentBalance.add(delta);
        if (newBalance.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient purse balance");
        }

        UserPurse entry = new UserPurse();
        entry.setUserId(user.getUserId());
        entry.setInitiatorId(initiatorId);
        entry.setTransactionId(transactionId);
        entry.setTransactionType(transactionType);
        entry.setAmount(amount);
        entry.setBalance(newBalance);
        entry.setComment(comment);
        entry.setStatus(PurseEntryStatus.POSTED);
        entry.setUpdatedAt(Instant.now());
        entry = userPurseRepository.save(entry);
        recordCashTransaction(transactionId, user.getUserId(), transactionType, amount, entry.getUpdatedAt());

        return toTransactionResponse(entry);
    }

    private void recordCashTransaction(
            UUID transactionId,
            Long userId,
            PurseTransactionType transactionType,
            BigDecimal amount,
            Instant timestamp) {
        TradeTransaction transaction = new TradeTransaction();
        transaction.setTransactionId(transactionId);
        transaction.setUserId(userId);
        transaction.setAssetId(null);
        transaction.setTransactionType(toTradeTransactionType(transactionType));
        transaction.setQuantity(BigDecimal.ZERO);
        transaction.setTransactionAmount(amount);
        transaction.setTimestamp(timestamp);
        tradeTransactionRepository.save(transaction);
    }

    private static TradeTransactionType toTradeTransactionType(PurseTransactionType transactionType) {
        return transactionType == PurseTransactionType.CASH_IN
                ? TradeTransactionType.CASH_IN
                : TradeTransactionType.CASH_OUT;
    }

    @Transactional(readOnly = true)
    public PurseBalanceListResponse listBalances(HttpServletRequest request, int page, int size) {
        PurseBalanceListQuery query = purseBalanceListQueryParser.parse(request, page, size);
        purseBalanceListQueryValidator.validate(query);
        Page<PurseBalanceQueryExecutor.PurseBalanceRow> pageResult = purseBalanceQueryExecutor.find(query);
        List<PurseBalanceListItemResponse> content = pageResult.getContent().stream()
                .map(row -> new PurseBalanceListItemResponse(
                        row.user().getUserId(),
                        row.user().getUsername(),
                        row.profile() != null ? row.profile().getFirstName() : null,
                        row.profile() != null ? row.profile().getLastName() : null,
                        row.profile() != null ? row.profile().getStatus() : null,
                        row.currentBalance(),
                        row.balanceAsOf()))
                .toList();
        return new PurseBalanceListResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PurseSummaryResponse getSummary(Long userId) {
        User user = requireUser(userId);
        List<UserPurse> entries = userPurseRepository.findByUserIdOrderByPurseEntryIdAsc(userId);

        if (entries.isEmpty()) {
            return new PurseSummaryResponse(user.getUserId(), user.getUsername(), BigDecimal.ZERO, null, 0);
        }

        UserPurse latest = entries.get(entries.size() - 1);
        return new PurseSummaryResponse(
                user.getUserId(),
                user.getUsername(),
                latest.getBalance(),
                latest.getUpdatedAt(),
                entries.size());
    }

    @Transactional(readOnly = true)
    public List<PurseTransactionResponse> getTransactions(Long userId) {
        requireUser(userId);
        return userPurseRepository.findByUserIdOrderByPurseEntryIdAsc(userId).stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    private User requireUser(Long userId) {
        return userRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private PurseTransactionResponse toTransactionResponse(UserPurse entry) {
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
