package com.dhafer.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ReimbursementCalculatorTest {

    private static BigDecimal d(String v) { return new BigDecimal(v); }

    @Test
    void appliesCoverageRate() {
        assertThat(ReimbursementCalculator.compute(d("50.00"), d("0.70"), null, d("5000")))
                .isEqualByComparingTo("35.00");
    }

    @Test
    void capsEligibleAmountBeforeApplyingRate() {
        // 200 claimed, cap 100, rate 70% -> 70.00
        assertThat(ReimbursementCalculator.compute(d("200.00"), d("0.70"), d("100.00"), d("5000")))
                .isEqualByComparingTo("70.00");
    }

    @Test
    void limitsToRemainingAnnualAllowance() {
        assertThat(ReimbursementCalculator.compute(d("100.00"), d("0.80"), null, d("30.00")))
                .isEqualByComparingTo("30.00");
    }

    @Test
    void returnsZeroWhenAllowanceIsUsedUp() {
        assertThat(ReimbursementCalculator.compute(d("100.00"), d("0.80"), null, d("-10.00")))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void roundsHalfUpToCents() {
        // 33.33 * 0.5 = 16.665 -> 16.67
        assertThat(ReimbursementCalculator.compute(d("33.33"), d("0.50"), null, d("5000")))
                .isEqualByComparingTo("16.67");
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> ReimbursementCalculator.compute(d("0"), d("0.5"), null, d("100")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReimbursementCalculator.compute(d("10"), d("1.5"), null, d("100")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
