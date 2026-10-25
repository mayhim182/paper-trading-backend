package com.papertrade.api.service.trade;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.Transaction;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.TransactionRepository;
import com.papertrade.api.repository.UserHoldingRepository;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.exception.TradeValidationException;
import com.papertrade.api.model.response.TransactionResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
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
    private final TransactionRepository transactionRepository;

    public TradeExecutionService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            AssetRepository assetRepository,
            UserPurseRepository userPurseRepository,
            UserHoldingRepository userHoldingRepository,
            TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.assetRepository = assetRepository;
        this.userPurseRepository = userPurseRepository;
        this.userHoldingRepository = userHoldingRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public TransactionResponse executeTrade(
            Long userId,
            Long assetId,
            TransactionType side,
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

        String purseComment = tradePurseComment(side, asset);
        BigDecimal realisedPnl = null;
        if (side == TransactionType.BUY) {
            applyPurseDelta(userId, initiatorId, transactionId, TransactionType.CASH_OUT, transactionAmount, purseComment);
            addHolding(userId, assetId, quantity, transactionAmount, unitPrice, tradeTime);
        } else {
            BigDecimal costBasis = removeHoldingAndComputeCostBasis(userId, assetId, quantity);
            realisedPnl = transactionAmount.subtract(costBasis);
            applyPurseDelta(userId, initiatorId, transactionId, TransactionType.CASH_IN, transactionAmount, purseComment);
        }

        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setUserId(userId);
        transaction.setAssetId(assetId);
        transaction.setTransactionType(side);
        transaction.setQuantity(quantity);
        transaction.setTransactionAmount(transactionAmount);
        transaction.setRealisedPnl(realisedPnl);
        transaction.setTimestamp(tradeTime);
        transactionRepository.save(transaction);

        String username =
                userRepository.findById(userId).map(user -> user.getUsername()).orElse(null);
        return toResponse(transaction, asset.getAssetName(), username);
    }

    static BigDecimal totalTransactionAmount(BigDecimal quantity, BigDecimal unitPrice) {
        return quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }

    private static String tradePurseComment(TransactionType side, Asset asset) {
        String action = side == TransactionType.BUY ? "BUY" : "SELL";
        return "Trade " + action + ": " + asset.getAssetName();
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
            TransactionType type,
            BigDecimal amount,
            String comment) {
        BigDecimal currentBalance = userPurseRepository
                .findFirstByUserIdOrderByPurseEntryIdDesc(userId)
                .map(UserPurse::getBalance)
                .orElse(BigDecimal.ZERO);

        BigDecimal delta = type == TransactionType.CASH_IN ? amount : amount.negate();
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

    private void addHolding(
            Long userId,
            Long assetId,
            BigDecimal quantity,
            BigDecimal cost,
            BigDecimal unitPrice,
            Instant purchasedAt) {
        UserHolding lot = new UserHolding();
        lot.setUserId(userId);
        lot.setAssetId(assetId);
        lot.setQuantity(quantity);
        lot.setPurchaseAmount(cost);
        lot.setUnitPrice(unitPrice);
        lot.setUpdatedAt(purchasedAt);
        userHoldingRepository.save(lot);
    }

    private BigDecimal removeHoldingAndComputeCostBasis(Long userId, Long assetId, BigDecimal quantity) {
        List<UserHolding> lots = userHoldingRepository.findByUserIdAndAssetIdAndQuantityGreaterThanOrderByUpdatedAtAsc(
                userId, assetId, BigDecimal.ZERO);
        if (lots.isEmpty()) {
            throw new TradeValidationException("No holding for asset");
        }
        BigDecimal available = lots.stream().map(UserHolding::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (available.compareTo(quantity) < 0) {
            throw new TradeValidationException("Insufficient quantity to sell");
        }
        BigDecimal remainingToSell = quantity;
        BigDecimal costBasis = BigDecimal.ZERO;
        for (UserHolding lot : lots) {
            if (remainingToSell.signum() == 0) {
                break;
            }
            BigDecimal sellFromLot = lot.getQuantity().min(remainingToSell);
            costBasis = costBasis.add(
                    sellFromLot.multiply(lot.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            BigDecimal lotRemainingQty = lot.getQuantity().subtract(sellFromLot);
            remainingToSell = remainingToSell.subtract(sellFromLot);
            if (lotRemainingQty.signum() == 0) {
                userHoldingRepository.delete(lot);
            } else {
                lot.setQuantity(lotRemainingQty);
                lot.setPurchaseAmount(
                        lot.getUnitPrice().multiply(lotRemainingQty).setScale(2, RoundingMode.HALF_UP));
                userHoldingRepository.save(lot);
            }
        }
        return costBasis.setScale(2, RoundingMode.HALF_UP);
    }

    static TransactionResponse toResponse(Transaction transaction, String assetName, String username) {
        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getUserId(),
                username,
                transaction.getAssetId(),
                assetName,
                transaction.getTransactionType(),
                transaction.getQuantity(),
                transaction.getTransactionAmount(),
                transaction.getRealisedPnl(),
                transaction.getTimestamp());
    }
}
