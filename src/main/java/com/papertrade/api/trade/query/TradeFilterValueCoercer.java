package com.papertrade.api.trade.query;

import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.exception.InvalidTradeListQueryException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

final class TradeFilterValueCoercer {

    private static final List<TransactionType> ASSET_TRADE_TYPES = List.of(TransactionType.BUY, TransactionType.SELL);

    private TradeFilterValueCoercer() {}

    static Long asLong(TradeListFilter filter) {
        try {
            return Long.parseLong(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw new InvalidTradeListQueryException(
                    "Invalid numeric value for field " + filter.field().apiName() + ": " + filter.value());
        }
    }

    static List<Long> asLongList(TradeListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> {
                    try {
                        return Long.parseLong(value);
                    } catch (NumberFormatException ex) {
                        throw new InvalidTradeListQueryException(
                                "Invalid numeric value for field " + filter.field().apiName() + ": " + value);
                    }
                })
                .toList();
    }

    static BigDecimal asBigDecimal(TradeListFilter filter) {
        try {
            return new BigDecimal(filter.value().trim());
        } catch (NumberFormatException ex) {
            throw new InvalidTradeListQueryException(
                    "Invalid numeric value for field " + filter.field().apiName() + ": " + filter.value());
        }
    }

    static Instant asInstant(TradeListFilter filter) {
        try {
            return Instant.parse(filter.value().trim());
        } catch (Exception ex) {
            throw new InvalidTradeListQueryException(
                    "Invalid timestamp value for field " + filter.field().apiName() + ": " + filter.value());
        }
    }

    static String asString(TradeListFilter filter) {
        String value = filter.value().trim();
        if (value.isEmpty()) {
            throw new InvalidTradeListQueryException(
                    "Filter value is required for field " + filter.field().apiName());
        }
        return value;
    }

    static TransactionType asTransactionType(TradeListFilter filter) {
        return parseTradeType(filter, filter.value().trim());
    }

    static List<TransactionType> asTransactionTypeList(TradeListFilter filter) {
        return Arrays.stream(filter.value().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> parseTradeType(filter, value))
                .toList();
    }

    private static TransactionType parseTradeType(TradeListFilter filter, String raw) {
        try {
            TransactionType type = TransactionType.valueOf(raw.toUpperCase());
            if (!ASSET_TRADE_TYPES.contains(type)) {
                throw new IllegalArgumentException("not a trade type");
            }
            return type;
        } catch (IllegalArgumentException ex) {
            throw new InvalidTradeListQueryException(
                    "Invalid transaction type for field " + filter.field().apiName() + ": " + raw);
        }
    }
}
