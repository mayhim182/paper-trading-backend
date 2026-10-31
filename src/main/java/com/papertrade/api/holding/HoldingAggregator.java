package com.papertrade.api.holding;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.UnrealisedPnlSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class HoldingAggregator {

    public List<HoldingResponse> aggregate(Long userId, List<UserHolding> lots, Map<Long, Asset> assets) {
        Map<Long, List<UserHolding>> byAsset = lots.stream().collect(Collectors.groupingBy(UserHolding::getAssetId));
        List<HoldingResponse> results = new ArrayList<>();
        for (Map.Entry<Long, List<UserHolding>> entry : byAsset.entrySet()) {
            Long assetId = entry.getKey();
            List<UserHolding> assetLots = entry.getValue();
            BigDecimal quantity = assetLots.stream()
                    .map(UserHolding::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (quantity.signum() <= 0) {
                continue;
            }
            BigDecimal purchaseAmount = assetLots.stream()
                    .map(UserHolding::getPurchaseAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal averageUnitPrice = purchaseAmount.divide(quantity, 6, RoundingMode.HALF_UP);
            Instant updatedAt = assetLots.stream()
                    .map(UserHolding::getUpdatedAt)
                    .max(Comparator.naturalOrder())
                    .orElse(Instant.EPOCH);
            Asset asset = assets.get(assetId);
            BigDecimal currentPrice = asset != null ? asset.getAssetPrice() : null;
            BigDecimal currentValue = null;
            BigDecimal unrealisedPnl = null;
            Instant priceAsOf = null;
            if (currentPrice != null) {
                currentValue = quantity.multiply(currentPrice).setScale(2, RoundingMode.HALF_UP);
                // purchaseAmount already includes buy brokerage; exit brokerage is deliberately not deducted.
                unrealisedPnl = currentValue.subtract(purchaseAmount);
                priceAsOf = asset.getPriceUpdatedAt();
            }
            results.add(new HoldingResponse(
                    userId,
                    assetId,
                    asset != null ? asset.getAssetName() : null,
                    quantity,
                    purchaseAmount,
                    averageUnitPrice,
                    updatedAt,
                    currentPrice,
                    currentValue,
                    unrealisedPnl,
                    priceAsOf));
        }
        return results;
    }

    public UnrealisedPnlSummaryResponse summarise(List<HoldingResponse> holdings) {
        List<HoldingResponse> priced =
                holdings.stream().filter(holding -> holding.currentValue() != null).toList();
        int unpricedCount = holdings.size() - priced.size();
        if (priced.isEmpty() && unpricedCount > 0) {
            return new UnrealisedPnlSummaryResponse(null, null, null, null, 0, unpricedCount);
        }
        BigDecimal investedAmount = sum(priced.stream().map(HoldingResponse::purchaseAmount).toList());
        BigDecimal currentValue = sum(priced.stream().map(HoldingResponse::currentValue).toList());
        Instant oldestPriceAsOf = priced.stream()
                .map(HoldingResponse::priceAsOf)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(null);
        return new UnrealisedPnlSummaryResponse(
                investedAmount,
                currentValue,
                currentValue.subtract(investedAmount),
                oldestPriceAsOf,
                priced.size(),
                unpricedCount);
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }
}
