package com.papertrade.api.service.trade;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.TradeTransaction;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.domain.UserHoldingId;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.PurseTransactionType;
import com.papertrade.api.enums.TradeTransactionType;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.TradeTransactionRepository;
import com.papertrade.api.repository.UserHoldingRepository;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.exception.TradeValidationException;
import com.papertrade.api.model.response.TradeTransactionResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TradeExecutionService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final AssetRepository assetRepository;
    private final UserPurseRepository userPurseRepository;
    private final UserHoldingRepository userHoldingRepository;
    private final TradeTransactionRepository tradeTransactionRepository;

    public TradeExecutionService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            AssetRepository assetRepository,
            UserPurseRepository userPurseRepository,
            UserHoldingRepository userHoldingRepository,
            TradeTransactionRepository tradeTransactionRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.assetRepository = assetRepository;
        this.userPurseRepository = userPurseRepository;
        this.userHoldingRepository = userHoldingRepository;
        this.tradeTransactionRepository = tradeTransactionRepository;
    }

    @Transactional
    public TradeTransactionResponse executeTrade(
            Long userId,
            Long assetId,
            TradeTransactionType side,
            BigDecimal quantity,
            BigDecimal unitPrice,
            Long initiatorId,
            Instant timestamp) {
        requireActiveUser(userId);
        Asset asset = assetRepository.findById(assetId).orElseThrow(() -> new TradeValidationException("Asset not found"));
        if (quantity.signum() <= 0) {
            throw new TradeValidationException("Quantity must be positive");
        }
        if (unitPrice.signum() <= 0) {
            throw new TradeValidationException("Unit price must be positive");
        }
        BigDecimal transactionAmount = totalTransactionAmount(quantity, unitPrice);

        UUID transactionId = UUID.randomUUID();
        Instant tradeTime = timestamp != null ? timestamp : Instant.now();

        if (side == TradeTransactionType.BUY) {
            applyPurseDelta(userId, initiatorId, transactionId, PurseTransactionType.CASH_OUT, transactionAmount, "Trade BUY");
            addHolding(userId, assetId, quantity, transactionAmount, tradeTime);
        } else {
            removeHolding(userId, assetId, quantity, tradeTime);
            applyPurseDelta(userId, initiatorId, transactionId, PurseTransactionType.CASH_IN, transactionAmount, "Trade SELL");
        }

        TradeTransaction trade = new TradeTransaction();
        trade.setTransactionId(transactionId);
        trade.setUserId(userId);
        trade.setAssetId(assetId);
        trade.setTransactionType(side);
        trade.setQuantity(quantity);
        trade.setTransactionAmount(transactionAmount);
        trade.setTimestamp(tradeTime);
        tradeTransactionRepository.save(trade);

        String username =
                userRepository.findById(userId).map(user -> user.getUsername()).orElse(null);
        return toResponse(trade, asset.getAssetName(), username);
    }

    static BigDecimal totalTransactionAmount(BigDecimal quantity, BigDecimal unitPrice) {
        return quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }

    private void requireActiveUser(Long userId) {
        userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        UserStatus status = userProfileRepository
                .findByUser_UserId(userId)
                .map(profile -> profile.getStatus())
                .orElse(UserStatus.inactive);
        if (status != UserStatus.active) {
            throw new TradeValidationException("User is not active");
        }
    }

    private void applyPurseDelta(
            Long userId,
            Long initiatorId,
            UUID transactionId,
            PurseTransactionType type,
            BigDecimal amount,
            String comment) {
        BigDecimal currentBalance = userPurseRepository
                .findFirstByUserIdOrderByPurseEntryIdDesc(userId)
                .map(UserPurse::getBalance)
                .orElse(BigDecimal.ZERO);

        BigDecimal delta = type == PurseTransactionType.CASH_IN ? amount : amount.negate();
        BigDecimal newBalance = currentBalance.add(delta);
        if (newBalance.signum() < 0) {
            throw new TradeValidationException("Insufficient purse balance");
        }

        UserPurse entry = new UserPurse();
        entry.setUserId(userId);
        entry.setInitiatorId(initiatorId);
        entry.setTransactionId(transactionId);
        entry.setTransactionType(type);
        entry.setAmount(amount);
        entry.setBalance(newBalance);
        entry.setComment(comment);
        entry.setStatus(PurseEntryStatus.POSTED);
        entry.setUpdatedAt(Instant.now());
        userPurseRepository.save(entry);
    }

    private void addHolding(Long userId, Long assetId, BigDecimal quantity, BigDecimal cost, Instant updatedAt) {
        UserHoldingId id = new UserHoldingId(userId, assetId);
        UserHolding holding = userHoldingRepository.findById(id).orElse(null);
        if (holding == null) {
            holding = new UserHolding();
            holding.setId(id);
            holding.setQuantity(quantity);
            holding.setPurchaseAmount(cost);
            holding.setUpdatedAt(updatedAt);
        } else {
            holding.setQuantity(holding.getQuantity().add(quantity));
            holding.setPurchaseAmount(holding.getPurchaseAmount().add(cost));
            holding.setUpdatedAt(updatedAt);
        }
        userHoldingRepository.save(holding);
    }

    private void removeHolding(Long userId, Long assetId, BigDecimal quantity, Instant updatedAt) {
        UserHoldingId id = new UserHoldingId(userId, assetId);
        UserHolding holding =
                userHoldingRepository.findById(id).orElseThrow(() -> new TradeValidationException("No holding for asset"));
        if (holding.getQuantity().compareTo(quantity) < 0) {
            throw new TradeValidationException("Insufficient quantity to sell");
        }
        BigDecimal remainingQty = holding.getQuantity().subtract(quantity);
        if (remainingQty.signum() == 0) {
            userHoldingRepository.delete(holding);
            return;
        }
        BigDecimal costPerUnit = holding.getPurchaseAmount().divide(holding.getQuantity(), 6, RoundingMode.HALF_UP);
        BigDecimal soldCost = costPerUnit.multiply(quantity);
        holding.setQuantity(remainingQty);
        holding.setPurchaseAmount(holding.getPurchaseAmount().subtract(soldCost));
        holding.setUpdatedAt(updatedAt);
        userHoldingRepository.save(holding);
    }

    static TradeTransactionResponse toResponse(TradeTransaction trade, String assetName, String username) {
        return new TradeTransactionResponse(
                trade.getTransactionId(),
                trade.getUserId(),
                username,
                trade.getAssetId(),
                assetName,
                trade.getTransactionType(),
                trade.getQuantity(),
                trade.getTransactionAmount(),
                trade.getTimestamp());
    }
}
