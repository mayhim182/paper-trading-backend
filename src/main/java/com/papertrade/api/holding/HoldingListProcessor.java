package com.papertrade.api.holding;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.exception.InvalidHoldingListQueryException;
import com.papertrade.api.holding.query.HoldingListField;
import com.papertrade.api.holding.query.HoldingListFilter;
import com.papertrade.api.holding.query.HoldingListQuery;
import com.papertrade.api.holding.query.HoldingListSort;
import com.papertrade.api.model.response.HoldingResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class HoldingListProcessor {

    public List<HoldingResponse> apply(List<HoldingResponse> holdings, HoldingListQuery query) {
        List<HoldingResponse> filtered = holdings.stream()
                .filter(holding -> matchesAll(holding, query.filters()))
                .toList();
        return sort(filtered, query.sorts());
    }

    private boolean matchesAll(HoldingResponse holding, List<HoldingListFilter> filters) {
        for (HoldingListFilter filter : filters) {
            if (!matches(holding, filter)) {
                return false;
            }
        }
        return true;
    }

    private boolean matches(HoldingResponse holding, HoldingListFilter filter) {
        return switch (filter.field().valueType()) {
            case LONG -> matchLong(fieldValueAsLong(holding, filter.field()), filter);
            case STRING -> matchString(fieldValueAsString(holding, filter.field()), filter);
            case BIG_DECIMAL -> matchBigDecimal(fieldValueAsBigDecimal(holding, filter.field()), filter);
            case INSTANT -> matchInstant(fieldValueAsInstant(holding, filter.field()), filter);
        };
    }

    private static Long fieldValueAsLong(HoldingResponse holding, HoldingListField field) {
        return switch (field) {
            case ASSET_ID -> holding.assetId();
            default -> throw new IllegalStateException("Not a long field: " + field);
        };
    }

    private static String fieldValueAsString(HoldingResponse holding, HoldingListField field) {
        if (field != HoldingListField.ASSET_NAME) {
            throw new IllegalStateException("Not a string field: " + field);
        }
        return holding.assetName() != null ? holding.assetName() : "";
    }

    private static BigDecimal fieldValueAsBigDecimal(HoldingResponse holding, HoldingListField field) {
        return switch (field) {
            case QUANTITY -> holding.quantity();
            case PURCHASE_AMOUNT -> holding.purchaseAmount();
            case AVERAGE_UNIT_PRICE -> holding.averageUnitPrice();
            case CURRENT_PRICE -> holding.currentPrice();
            case CURRENT_VALUE -> holding.currentValue();
            case UNREALISED_PNL -> holding.unrealisedPnl();
            default -> throw new IllegalStateException("Not a decimal field: " + field);
        };
    }

    private static Instant fieldValueAsInstant(HoldingResponse holding, HoldingListField field) {
        return switch (field) {
            case UPDATED_AT -> holding.updatedAt();
            case PRICE_AS_OF -> holding.priceAsOf();
            default -> throw new IllegalStateException("Not an instant field: " + field);
        };
    }

    private boolean matchLong(Long value, HoldingListFilter filter) {
        Long filterValue = parseLong(filter);
        return switch (filter.operator()) {
            case EQ -> value.equals(filterValue);
            case NE -> !value.equals(filterValue);
            case IN -> parseLongList(filter).contains(value);
            default -> throw unsupported(filter);
        };
    }

    private boolean matchString(String value, HoldingListFilter filter) {
        String raw = filter.value().trim();
        String lowerValue = value.toLowerCase();
        String lowerFilter = raw.toLowerCase();
        return switch (filter.operator()) {
            case EQ -> lowerValue.equals(lowerFilter);
            case NE -> !lowerValue.equals(lowerFilter);
            case CONTAINS -> lowerValue.contains(lowerFilter);
            case STARTS_WITH -> lowerValue.startsWith(lowerFilter);
            default -> throw unsupported(filter);
        };
    }

    /** Price-derived values are null for unpriced holdings; those never match a numeric or date filter. */
    private boolean matchBigDecimal(BigDecimal value, HoldingListFilter filter) {
        BigDecimal filterValue = parseBigDecimal(filter);
        if (value == null) {
            return false;
        }
        return switch (filter.operator()) {
            case EQ -> value.compareTo(filterValue) == 0;
            case GT -> value.compareTo(filterValue) > 0;
            case GTE -> value.compareTo(filterValue) >= 0;
            case LT -> value.compareTo(filterValue) < 0;
            case LTE -> value.compareTo(filterValue) <= 0;
            default -> throw unsupported(filter);
        };
    }

    private boolean matchInstant(Instant value, HoldingListFilter filter) {
        Instant filterValue = parseInstant(filter);
        if (value == null) {
            return false;
        }
        return switch (filter.operator()) {
            case EQ -> value.equals(filterValue);
            case GT -> value.isAfter(filterValue);
            case GTE -> !value.isBefore(filterValue);
            case LT -> value.isBefore(filterValue);
            case LTE -> !value.isAfter(filterValue);
            default -> throw unsupported(filter);
        };
    }

    private List<HoldingResponse> sort(List<HoldingResponse> holdings, List<HoldingListSort> sorts) {
        if (sorts.isEmpty()) {
            return holdings.stream()
                    .sorted(Comparator.comparing(HoldingResponse::assetId))
                    .toList();
        }
        Comparator<HoldingResponse> comparator = null;
        for (HoldingListSort sort : sorts) {
            Comparator<HoldingResponse> next = comparatorFor(sort);
            comparator = comparator == null ? next : comparator.thenComparing(next);
        }
        return holdings.stream().sorted(comparator).toList();
    }

    private Comparator<HoldingResponse> comparatorFor(HoldingListSort sort) {
        return switch (sort.field()) {
            case ASSET_ID -> by(HoldingResponse::assetId, sort);
            case ASSET_NAME -> by(h -> h.assetName() != null ? h.assetName().toLowerCase() : "", sort);
            case QUANTITY -> by(HoldingResponse::quantity, sort);
            case PURCHASE_AMOUNT -> by(HoldingResponse::purchaseAmount, sort);
            case AVERAGE_UNIT_PRICE -> by(HoldingResponse::averageUnitPrice, sort);
            case UPDATED_AT -> by(HoldingResponse::updatedAt, sort);
            case CURRENT_PRICE -> by(HoldingResponse::currentPrice, sort);
            case CURRENT_VALUE -> by(HoldingResponse::currentValue, sort);
            case UNREALISED_PNL -> by(HoldingResponse::unrealisedPnl, sort);
            case PRICE_AS_OF -> by(HoldingResponse::priceAsOf, sort);
        };
    }

    /** Unpriced holdings have null price-derived values; they sort last in either direction. */
    private static <T extends Comparable<? super T>> Comparator<HoldingResponse> by(
            Function<HoldingResponse, T> key, HoldingListSort sort) {
        Comparator<T> order = sort.direction() == Sort.Direction.DESC
                ? Comparator.reverseOrder()
                : Comparator.naturalOrder();
        return Comparator.comparing(key, Comparator.nullsLast(order));
    }

    private static Long parseLong(HoldingListFilter filter) {
        try {
            return Long.parseLong(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw invalidValue(filter);
        }
    }

    private static List<Long> parseLongList(HoldingListFilter filter) {
        List<Long> values = new ArrayList<>();
        for (String part : filter.value().split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                values.add(Long.parseLong(trimmed));
            } catch (NumberFormatException ex) {
                throw invalidValue(filter);
            }
        }
        return values;
    }

    private static BigDecimal parseBigDecimal(HoldingListFilter filter) {
        try {
            return new BigDecimal(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw invalidValue(filter);
        }
    }

    private static Instant parseInstant(HoldingListFilter filter) {
        try {
            return Instant.parse(filter.value().trim());
        } catch (Exception ex) {
            throw invalidValue(filter);
        }
    }

    private static InvalidHoldingListQueryException invalidValue(HoldingListFilter filter) {
        return new InvalidHoldingListQueryException(
                "Invalid value for field " + filter.field().apiName() + ": " + filter.value());
    }

    private static InvalidHoldingListQueryException unsupported(HoldingListFilter filter) {
        return new InvalidHoldingListQueryException(
                "Operator " + filter.operator().apiName() + " is not supported for field: "
                        + filter.field().apiName());
    }
}
