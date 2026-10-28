package com.papertrade.api.service.brokerage;

import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.user.BrokeragePolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class BrokerageService {

    /**
     * Brokerage charged on a single trade as per the user's configuration: FIXED is a flat amount per trade
     * regardless of quantity; PERCENTAGE is a percent of the trade value (quantity x unit price).
     */
    public BigDecimal calculateBrokerage(UserProfile profile, BigDecimal tradeValue) {
        Objects.requireNonNull(profile, "profile");
        return calculateBrokerage(
                BrokeragePolicy.resolveType(profile.getBrokerageType()),
                BrokeragePolicy.resolveValue(profile.getBrokerageValue()),
                tradeValue);
    }

    public BigDecimal calculateBrokerage(BrokerageType type, BigDecimal configuredValue, BigDecimal tradeValue) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(configuredValue, "configuredValue");
        Objects.requireNonNull(tradeValue, "tradeValue");
        if (tradeValue.signum() < 0) {
            throw new IllegalArgumentException("tradeValue must not be negative");
        }
        BigDecimal brokerage = switch (type) {
            case FIXED -> configuredValue;
            case PERCENTAGE -> tradeValue.multiply(configuredValue).movePointLeft(2);
        };
        return brokerage.setScale(2, RoundingMode.HALF_UP);
    }
}
