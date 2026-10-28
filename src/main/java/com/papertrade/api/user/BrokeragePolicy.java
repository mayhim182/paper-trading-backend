package com.papertrade.api.user;

import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.exception.InvalidBrokerageException;
import java.math.BigDecimal;
import java.util.Objects;

public final class BrokeragePolicy {

    public static final BrokerageType DEFAULT_TYPE = BrokerageType.PERCENTAGE;
    public static final BigDecimal DEFAULT_VALUE = new BigDecimal("20");
    public static final BigDecimal MAX_PERCENTAGE = new BigDecimal("100");

    private BrokeragePolicy() {}

    public static BrokerageType resolveType(BrokerageType requested) {
        return requested != null ? requested : DEFAULT_TYPE;
    }

    public static BigDecimal resolveValue(BigDecimal requested) {
        return requested != null ? requested : DEFAULT_VALUE;
    }

    public static void validate(BrokerageType type, BigDecimal value) {
        Objects.requireNonNull(type, "brokerageType");
        Objects.requireNonNull(value, "brokerageValue");
        if (value.signum() < 0) {
            throw new InvalidBrokerageException("brokerageValue must not be negative");
        }
        if (type == BrokerageType.PERCENTAGE && value.compareTo(MAX_PERCENTAGE) > 0) {
            throw new InvalidBrokerageException(
                    "brokerageValue must not exceed 100 when brokerageType is PERCENTAGE");
        }
    }
}
