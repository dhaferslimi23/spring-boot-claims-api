package com.dhafer.claims.coverage;

import com.dhafer.claims.claim.ClaimType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoverageRuleRepository extends JpaRepository<CoverageRule, Long> {
    Optional<CoverageRule> findByClaimType(ClaimType claimType);
}
