package com.dhafer.claims.coverage;

import com.dhafer.claims.claim.ClaimType;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "coverage_rule")
public class CoverageRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, unique = true, length = 20)
    private ClaimType claimType;

    /** Share of the eligible amount that is reimbursed, between 0 and 1. */
    @Column(name = "coverage_rate", nullable = false, precision = 5, scale = 4)
    private BigDecimal coverageRate;

    /** Maximum eligible amount per claim; null means no cap. */
    @Column(name = "per_claim_cap", precision = 12, scale = 2)
    private BigDecimal perClaimCap;

    protected CoverageRule() {}

    public Long getId() { return id; }
    public ClaimType getClaimType() { return claimType; }
    public BigDecimal getCoverageRate() { return coverageRate; }
    public BigDecimal getPerClaimCap() { return perClaimCap; }

    public void update(BigDecimal coverageRate, BigDecimal perClaimCap) {
        this.coverageRate = coverageRate;
        this.perClaimCap = perClaimCap;
    }
}
