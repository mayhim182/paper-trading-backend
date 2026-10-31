package com.papertrade.api.holding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.exception.InvalidHoldingListQueryException;
import com.papertrade.api.holding.query.HoldingListField;
import com.papertrade.api.holding.query.HoldingListFilter;
import com.papertrade.api.holding.query.HoldingListQuery;
import com.papertrade.api.holding.query.HoldingListSort;
import com.papertrade.api.model.response.HoldingResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class HoldingListProcessorTest {

    private static final Instant OLD = Instant.parse("2026-10-29T10:00:00Z");
    private static final Instant NEW = Instant.parse("2026-10-31T10:00:00Z");

    private final HoldingListProcessor processor = new HoldingListProcessor();

    // assetId 1: profit 50 at price 15 (old), assetId 2: loss 20 at price 8 (new), assetId 3: unpriced
    private final List<HoldingResponse> holdings = List.of(
            priced(1L, "15.00", "150.00", "50.00", OLD),
            priced(2L, "8.00", "80.00", "-20.00", NEW),
            unpriced(3L));

    @Test
    void unrealisedPnlFilterMatchesPricedHoldingsOnly() {
        assertThat(assetIds(filter(HoldingListField.UNREALISED_PNL, FilterOperator.GT, "0"))).containsExactly(1L);
        assertThat(assetIds(filter(HoldingListField.UNREALISED_PNL, FilterOperator.LT, "0"))).containsExactly(2L);
        assertThat(assetIds(filter(HoldingListField.UNREALISED_PNL, FilterOperator.GTE, "-1000")))
                .containsExactly(1L, 2L);
    }

    @Test
    void currentValueAndCurrentPriceFiltersWork() {
        assertThat(assetIds(filter(HoldingListField.CURRENT_VALUE, FilterOperator.LTE, "80"))).containsExactly(2L);
        assertThat(assetIds(filter(HoldingListField.CURRENT_PRICE, FilterOperator.EQ, "15"))).containsExactly(1L);
    }

    @Test
    void priceAsOfFilterFindsStalePrices() {
        assertThat(assetIds(filter(HoldingListField.PRICE_AS_OF, FilterOperator.LT, "2026-10-30T00:00:00Z")))
                .containsExactly(1L);
    }

    @Test
    void sortingByUnrealisedPnlKeepsUnpricedHoldingsLastInBothDirections() {
        assertThat(assetIds(sort(HoldingListField.UNREALISED_PNL, Sort.Direction.DESC))).containsExactly(1L, 2L, 3L);
        assertThat(assetIds(sort(HoldingListField.UNREALISED_PNL, Sort.Direction.ASC))).containsExactly(2L, 1L, 3L);
    }

    @Test
    void sortingByPriceAsOfKeepsUnpricedHoldingsLast() {
        assertThat(assetIds(sort(HoldingListField.PRICE_AS_OF, Sort.Direction.ASC))).containsExactly(1L, 2L, 3L);
        assertThat(assetIds(sort(HoldingListField.PRICE_AS_OF, Sort.Direction.DESC))).containsExactly(2L, 1L, 3L);
    }

    @Test
    void existingSortsAreUnchanged() {
        assertThat(assetIds(sort(HoldingListField.ASSET_ID, Sort.Direction.DESC))).containsExactly(3L, 2L, 1L);
        assertThat(assetIds(sort(HoldingListField.ASSET_ID, Sort.Direction.ASC))).containsExactly(1L, 2L, 3L);
    }

    @Test
    void invalidFilterValueIsRejected() {
        assertThatThrownBy(() -> filter(HoldingListField.UNREALISED_PNL, FilterOperator.GT, "abc"))
                .isInstanceOf(InvalidHoldingListQueryException.class)
                .hasMessage("Invalid value for field unrealisedPnl: abc");
    }

    private List<HoldingResponse> filter(HoldingListField field, FilterOperator operator, String value) {
        return processor.apply(
                holdings, new HoldingListQuery(0, 20, List.of(new HoldingListFilter(field, operator, value)), List.of()));
    }

    private List<HoldingResponse> sort(HoldingListField field, Sort.Direction direction) {
        return processor.apply(
                holdings, new HoldingListQuery(0, 20, List.of(), List.of(new HoldingListSort(field, direction))));
    }

    private static List<Long> assetIds(List<HoldingResponse> result) {
        return result.stream().map(HoldingResponse::assetId).toList();
    }

    private static HoldingResponse priced(
            Long assetId, String price, String currentValue, String unrealisedPnl, Instant priceAsOf) {
        return new HoldingResponse(
                1L,
                assetId,
                "Asset " + assetId,
                BigDecimal.TEN,
                new BigDecimal(currentValue).subtract(new BigDecimal(unrealisedPnl)),
                BigDecimal.ONE,
                OLD,
                new BigDecimal(price),
                new BigDecimal(currentValue),
                new BigDecimal(unrealisedPnl),
                priceAsOf);
    }

    private static HoldingResponse unpriced(Long assetId) {
        return new HoldingResponse(
                1L, assetId, "Asset " + assetId, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ONE, OLD,
                null, null, null, null);
    }
}
