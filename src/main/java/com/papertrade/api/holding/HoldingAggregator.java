package com.papertrade.api.holding;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.model.response.HoldingResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
            results.add(new HoldingResponse(
                    userId,
                    assetId,
                    asset != null ? asset.getAssetName() : null,
                    quantity,
                    purchaseAmount,
                    averageUnitPrice,
                    updatedAt));
        }
        return results;
    }
}
