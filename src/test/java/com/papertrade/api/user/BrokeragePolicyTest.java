package com.papertrade.api.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.exception.InvalidBrokerageException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class BrokeragePolicyTest {

    @Test
    void resolveTypeDefaultsToPercentage() {
        assertThat(BrokeragePolicy.resolveType(null)).isEqualTo(BrokerageType.PERCENTAGE);
    }

    @Test
    void resolveTypeKeepsRequestedValue() {
        assertThat(BrokeragePolicy.resolveType(BrokerageType.FIXED)).isEqualTo(BrokerageType.FIXED);
    }

    @Test
    void resolveValueDefaultsToTwenty() {
        assertThat(BrokeragePolicy.resolveValue(null)).isEqualByComparingTo("20");
    }

    @Test
    void resolveValueKeepsRequestedValue() {
        assertThat(BrokeragePolicy.resolveValue(new BigDecimal("7.5"))).isEqualByComparingTo("7.5");
    }

    @Test
    void defaultsPassValidation() {
        assertThatCode(() -> BrokeragePolicy.validate(BrokeragePolicy.DEFAULT_TYPE, BrokeragePolicy.DEFAULT_VALUE))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.0001", "55.25", "100", "100.0000"})
    void percentageWithinZeroToHundredIsValid(String value) {
        assertThatCode(() -> BrokeragePolicy.validate(BrokerageType.PERCENTAGE, new BigDecimal(value)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.0001", "101", "250"})
    void percentageAboveHundredIsRejected(String value) {
        assertThatThrownBy(() -> BrokeragePolicy.validate(BrokerageType.PERCENTAGE, new BigDecimal(value)))
                .isInstanceOf(InvalidBrokerageException.class)
                .hasMessage("brokerageValue must not exceed 100 when brokerageType is PERCENTAGE");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "100.5", "5000"})
    void fixedHasNoUpperLimit(String value) {
        assertThatCode(() -> BrokeragePolicy.validate(BrokerageType.FIXED, new BigDecimal(value)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(BrokerageType.class)
    void negativeValueIsRejectedForEveryType(BrokerageType type) {
        assertThatThrownBy(() -> BrokeragePolicy.validate(type, new BigDecimal("-0.01")))
                .isInstanceOf(InvalidBrokerageException.class)
                .hasMessage("brokerageValue must not be negative");
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThatThrownBy(() -> BrokeragePolicy.validate(null, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> BrokeragePolicy.validate(BrokerageType.FIXED, null))
                .isInstanceOf(NullPointerException.class);
    }
}
