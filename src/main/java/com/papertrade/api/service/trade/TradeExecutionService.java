package com.papertrade.api.service.trade;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.Transaction;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.domain.UserProfile;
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
import com.papertrade.api.service.brokerage.BrokerageService;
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
    private final BrokerageService brokerageService;

    public TradeExecutionService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            AssetRepository assetRepository,
            UserPurseRepository userPurseRepository,
            UserHoldingRepository userHoldingRepository,
            TransactionRepository transactionRepository,
            BrokerageService brokerageService) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.assetRepository = assetRepository;
        this.userPurseRepository = userPurseRepository;
        this.userHoldingRepository = userHoldingRepository;
        this.transactionRepository = transactionRepository;
        this.brokerageService = brokerageService;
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
        UserProfile profile = requireActiveUser(userId);
        Asset asset = assetRepository.findById(assetId).orElseThrow(() -> new TradeValidationException("Asset not found"));
        if (quantity.signum() <= 0) {
            throw new TradeValidationException("Quantity must be positive");
        }
        if (unitPrice.signum() <= 0) {
            throw new TradeValidationException("Unit price must be positive");
        }
        BigDecimal tradeValue = totalTransactionAmount(quantity, unitPrice);
        BigDecimal brokerage = brokerageService.calculateBrokerage(profile, tradeValue);

        UUID transactionId = UUID.randomUUID();
        Instant tradeTime = timestamp != null ? timestamp : Instant.now();

        String purseComment = tradePurseComment(side, asset);
        BigDecimal transactionAmount;
        BigDecimal realisedPnl = null;
        if (side == TransactionType.BUY) {
            transactionAmount = tradeValue.add(brokerage);
            applyPurseDelta(userId, initiatorId, transactionId, TransactionType.CASH_OUT, transactionAmount, purseComment);
            addHolding(userId, assetId, quantity, transactionAmount, unitPrice, tradeTime);
        } else {
            if (brokerage.compareTo(tradeValue) > 0) {
                throw new TradeValidationException("Brokerage exceeds sell amount");
            }
            transactionAmount = tradeValue.subtract(brokerage);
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

    private UserProfile requireActiveUser(Long userId) {
        userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        return userProfileRepository
                .findByUser_UserId(userId)
                .filter(profile -> profile.getStatus() == UserStatus.active)
                .orElseThrow(() -> new TradeValidationException("User is not active"));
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
            BigDecimal lotRemainingQty = lot.getQuantity().subtract(sellFromLot);
            remainingToSell = remainingToSell.subtract(sellFromLot);
            // Cost comes from the lot's purchase amount (which includes buy brokerage), not unit price.
            // The remaining lot keeps purchaseAmount minus the allocated cost so no rounding cent is lost.
            BigDecimal allocatedCost = lotRemainingQty.signum() == 0
                    ? lot.getPurchaseAmount()
                    : lot.getPurchaseAmount()
                            .multiply(sellFromLot)
                            .divide(lot.getQuantity(), 2, RoundingMode.HALF_UP);
            costBasis = costBasis.add(allocatedCost);
            if (lotRemainingQty.signum() == 0) {
                userHoldingRepository.delete(lot);
            } else {
                lot.setQuantity(lotRemainingQty);
                lot.setPurchaseAmount(lot.getPurchaseAmount().subtract(allocatedCost));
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
