package com.papertrade.api.holding;

import static org.assertj.core.api.Assertions.assertThat;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.UnrealisedPnlSummaryResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HoldingAggregatorTest {

    private static final Long USER_ID = 7L;
    private static final Instant T1 = Instant.parse("2026-10-30T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-10-31T10:00:00Z");

    private final HoldingAggregator aggregator = new HoldingAggregator();

    @Test
    void unrealisedPnlIsCurrentValueMinusBrokerageInclusivePurchaseAmount() {
        Asset asset = asset(1L, "Infosys", "50.50", T1);
        List<UserHolding> lots = List.of(
                lot(1L, "10", "440.00"), // includes buy brokerage
                lot(1L, "5", "260.00"));

        HoldingResponse holding = single(aggregator.aggregate(USER_ID, lots, Map.of(1L, asset)));

        assertThat(holding.quantity()).isEqualByComparingTo("15");
        assertThat(holding.purchaseAmount()).isEqualByComparingTo("700.00");
        assertThat(holding.currentPrice()).isEqualByComparingTo("50.50");
        assertThat(holding.currentValue()).isEqualByComparingTo("757.50");
        assertThat(holding.unrealisedPnl()).isEqualByComparingTo("57.50");
        assertThat(holding.priceAsOf()).isEqualTo(T1);
    }

    @Test
    void unrealisedLossIsNegative() {
        Asset asset = asset(1L, "Loss Co", "8.00", T1);

        HoldingResponse holding =
                single(aggregator.aggregate(USER_ID, List.of(lot(1L, "10", "100.00")), Map.of(1L, asset)));

        assertThat(holding.currentValue()).isEqualByComparingTo("80.00");
        assertThat(holding.unrealisedPnl()).isEqualByComparingTo("-20.00");
    }

    @Test
    void currentValueIsRoundedHalfUpToTwoDecimals() {
        Asset asset = asset(1L, "Round Co", "33.3333", T1);

        HoldingResponse holding =
                single(aggregator.aggregate(USER_ID, List.of(lot(1L, "3", "90.00")), Map.of(1L, asset)));

        // 3 x 33.3333 = 99.9999
        assertThat(holding.currentValue()).isEqualByComparingTo("100.00");
        assertThat(holding.currentValue().scale()).isEqualTo(2);
        assertThat(holding.unrealisedPnl()).isEqualByComparingTo("10.00");
    }

    @Test
    void holdingOfUnpricedAssetHasNullPriceFields() {
        Asset asset = new Asset();
        asset.setAssetId(1L);
        asset.setAssetName("No Price Co");

        HoldingResponse holding =
                single(aggregator.aggregate(USER_ID, List.of(lot(1L, "2", "20.00")), Map.of(1L, asset)));

        assertThat(holding.purchaseAmount()).isEqualByComparingTo("20.00");
        assertThat(holding.currentPrice()).isNull();
        assertThat(holding.currentValue()).isNull();
        assertThat(holding.unrealisedPnl()).isNull();
        assertThat(holding.priceAsOf()).isNull();
    }

    @Test
    void summaryCoversPricedHoldingsOnlyAndUsesOldestPriceTimestamp() {
        Map<Long, Asset> assets = Map.of(
                1L, asset(1L, "A", "12.00", T2),
                2L, asset(2L, "B", "5.00", T1),
                3L, unpricedAsset(3L));
        List<UserHolding> lots = List.of(
                lot(1L, "10", "100.00"), // value 120, P&L +20
                lot(2L, "10", "60.00"), // value 50, P&L -10
                lot(3L, "1", "999.00")); // unpriced, excluded

        UnrealisedPnlSummaryResponse summary = aggregator.summarise(aggregator.aggregate(USER_ID, lots, assets));

        assertThat(summary.investedAmount()).isEqualByComparingTo("160.00");
        assertThat(summary.currentValue()).isEqualByComparingTo("170.00");
        assertThat(summary.unrealisedPnl()).isEqualByComparingTo("10.00");
        assertThat(summary.priceAsOf()).isEqualTo(T1);
        assertThat(summary.pricedHoldingCount()).isEqualTo(2);
        assertThat(summary.unpricedHoldingCount()).isEqualTo(1);
    }

    @Test
    void summaryAmountsAreNullWhenEveryHoldingIsUnpriced() {
        List<HoldingResponse> holdings = aggregator.aggregate(
                USER_ID, List.of(lot(3L, "1", "50.00")), Map.of(3L, unpricedAsset(3L)));

        UnrealisedPnlSummaryResponse summary = aggregator.summarise(holdings);

        assertThat(summary.investedAmount()).isNull();
        assertThat(summary.currentValue()).isNull();
        assertThat(summary.unrealisedPnl()).isNull();
        assertThat(summary.priceAsOf()).isNull();
        assertThat(summary.pricedHoldingCount()).isZero();
        assertThat(summary.unpricedHoldingCount()).isEqualTo(1);
    }

    @Test
    void summaryIsZeroWhenUserHasNoHoldings() {
        UnrealisedPnlSummaryResponse summary = aggregator.summarise(List.of());

        assertThat(summary.investedAmount()).isEqualByComparingTo("0.00");
        assertThat(summary.currentValue()).isEqualByComparingTo("0.00");
        assertThat(summary.unrealisedPnl()).isEqualByComparingTo("0.00");
        assertThat(summary.priceAsOf()).isNull();
        assertThat(summary.pricedHoldingCount()).isZero();
        assertThat(summary.unpricedHoldingCount()).isZero();
    }

    private static HoldingResponse single(List<HoldingResponse> holdings) {
        assertThat(holdings).hasSize(1);
        return holdings.get(0);
    }

    private static Asset asset(Long assetId, String name, String price, Instant priceUpdatedAt) {
        Asset asset = new Asset();
        asset.setAssetId(assetId);
        asset.setAssetName(name);
        asset.updatePrice(new BigDecimal(price), priceUpdatedAt);
        return asset;
    }

    private static Asset unpricedAsset(Long assetId) {
        Asset asset = new Asset();
        asset.setAssetId(assetId);
        asset.setAssetName("Unpriced " + assetId);
        return asset;
    }

    private static UserHolding lot(Long assetId, String quantity, String purchaseAmount) {
        UserHolding lot = new UserHolding();
        lot.setUserId(USER_ID);
        lot.setAssetId(assetId);
        lot.setQuantity(new BigDecimal(quantity));
        lot.setPurchaseAmount(new BigDecimal(purchaseAmount));
        lot.setUpdatedAt(T1);
        return lot;
    }
}
