package com.dhafer.claims.claim;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Computes the reimbursement for a claim.
 * <ol>
 *   <li>the eligible amount is the claimed amount, limited by the per-claim cap if there is one</li>
 *   <li>the reimbursement is the eligible amount times the coverage rate, rounded to cents</li>
 *   <li>it is then limited by what remains of the member's annual allowance</li>
 * </ol>
 */
public final class ReimbursementCalculator {
    private ReimbursementCalculator() {}

    public static BigDecimal compute(BigDecimal amount, BigDecimal coverageRate,
                                     BigDecimal perClaimCap, BigDecimal remainingAnnualAllowance) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (coverageRate == null || coverageRate.signum() < 0 || coverageRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Coverage rate must be between 0 and 1");
        }
        BigDecimal eligible = perClaimCap == null ? amount : amount.min(perClaimCap);
        BigDecimal reimbursement = eligible.multiply(coverageRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal allowance = remainingAnnualAllowance.max(BigDecimal.ZERO);
        return reimbursement.min(allowance).setScale(2, RoundingMode.HALF_UP);
    }
}
