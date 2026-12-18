package com.dhafer.claims.coverage;

import com.dhafer.claims.claim.ClaimType;
import com.dhafer.claims.web.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coverage-rules")
public class CoverageController {
    private final CoverageRuleRepository rules;

    public CoverageController(CoverageRuleRepository rules) { this.rules = rules; }

    public record CoverageRuleResponse(ClaimType claimType, BigDecimal coverageRate, BigDecimal perClaimCap) {
        static CoverageRuleResponse of(CoverageRule r) {
            return new CoverageRuleResponse(r.getClaimType(), r.getCoverageRate(), r.getPerClaimCap());
        }
    }

    public record UpdateRuleRequest(
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal coverageRate,
            @Positive BigDecimal perClaimCap) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<CoverageRuleResponse> list() {
        return rules.findAll().stream().map(CoverageRuleResponse::of).toList();
    }

    @PutMapping("/{type}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CoverageRuleResponse update(@PathVariable ClaimType type, @Valid @RequestBody UpdateRuleRequest req) {
        CoverageRule rule = rules.findByClaimType(type)
                .orElseThrow(() -> new NotFoundException("No coverage rule for " + type));
        rule.update(req.coverageRate(), req.perClaimCap());
        return CoverageRuleResponse.of(rule);
    }
}
