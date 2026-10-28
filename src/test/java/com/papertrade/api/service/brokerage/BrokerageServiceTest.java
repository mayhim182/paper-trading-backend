package com.papertrade.api.service.brokerage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.BrokerageType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BrokerageServiceTest {

    private final BrokerageService brokerageService = new BrokerageService();

    @ParameterizedTest
    @CsvSource({
        // configured %, trade value, expected brokerage
        "20,     500.00,  100.00",
        "0.5,    1000.00, 5.00",
        "100,    250.00,  250.00",
        "0,      999.99,  0.00",
        "1.5,    333.33,  5.00", // 4.99995 rounds half-up
        "0.0333, 100.00,  0.03", // 0.0333 rounds down
        "12.5,   0.00,    0.00"
    })
    void percentageIsPercentOfTradeValueRoundedToTwoDecimals(String percent, String tradeValue, String expected) {
        BigDecimal brokerage = brokerageService.calculateBrokerage(
                BrokerageType.PERCENTAGE, new BigDecimal(percent), new BigDecimal(tradeValue));

        assertThat(brokerage).isEqualByComparingTo(expected);
        assertThat(brokerage.scale()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({
        "25,      10.00",
        "25,      100000.00",
        "25,      0.00",
        "150,     100.00",
    })
    void fixedIsFlatAmountRegardlessOfTradeValue(String fixed, String tradeValue) {
        BigDecimal brokerage = brokerageService.calculateBrokerage(
                BrokerageType.FIXED, new BigDecimal(fixed), new BigDecimal(tradeValue));

        assertThat(brokerage).isEqualByComparingTo(fixed);
        assertThat(brokerage.scale()).isEqualTo(2);
    }

    @Test
    void fixedValueWithMoreThanTwoDecimalsIsRoundedHalfUp() {
        BigDecimal brokerage = brokerageService.calculateBrokerage(
                BrokerageType.FIXED, new BigDecimal("12.3450"), new BigDecimal("100.00"));

        assertThat(brokerage).isEqualByComparingTo("12.35");
    }

    @Test
    void usesProfileConfiguration() {
        UserProfile profile = new UserProfile();
        profile.setBrokerageType(BrokerageType.FIXED);
        profile.setBrokerageValue(new BigDecimal("40"));

        assertThat(brokerageService.calculateBrokerage(profile, new BigDecimal("1000.00")))
                .isEqualByComparingTo("40.00");
    }

    @Test
    void newProfileUsesDefaultTwentyPercent() {
        assertThat(brokerageService.calculateBrokerage(new UserProfile(), new BigDecimal("500.00")))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void profileWithMissingConfigurationFallsBackToDefaults() {
        UserProfile profile = new UserProfile();
        profile.setBrokerageType(null);
        profile.setBrokerageValue(null);

        assertThat(brokerageService.calculateBrokerage(profile, new BigDecimal("500.00")))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void negativeTradeValueIsRejected() {
        assertThatThrownBy(() -> brokerageService.calculateBrokerage(
                        BrokerageType.PERCENTAGE, BigDecimal.TEN, new BigDecimal("-1.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThatThrownBy(() -> brokerageService.calculateBrokerage((UserProfile) null, BigDecimal.TEN))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> brokerageService.calculateBrokerage(null, BigDecimal.TEN, BigDecimal.TEN))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> brokerageService.calculateBrokerage(BrokerageType.FIXED, null, BigDecimal.TEN))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> brokerageService.calculateBrokerage(BrokerageType.FIXED, BigDecimal.TEN, null))
                .isInstanceOf(NullPointerException.class);
    }
}
