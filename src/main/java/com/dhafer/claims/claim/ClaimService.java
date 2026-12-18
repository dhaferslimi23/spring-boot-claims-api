package com.dhafer.claims.claim;

import com.dhafer.claims.claim.ClaimDtos.*;
import com.dhafer.claims.coverage.CoverageRule;
import com.dhafer.claims.coverage.CoverageRuleRepository;
import com.dhafer.claims.user.Role;
import com.dhafer.claims.user.User;
import com.dhafer.claims.user.UserRepository;
import com.dhafer.claims.web.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimService {
    private static final Set<ClaimStatus> COUNTED = Set.of(ClaimStatus.APPROVED, ClaimStatus.PAID);

    private final ClaimRepository claims;
    private final ClaimEventRepository events;
    private final UserRepository users;
    private final CoverageRuleRepository rules;

    public ClaimService(ClaimRepository claims, ClaimEventRepository events,
                        UserRepository users, CoverageRuleRepository rules) {
        this.claims = claims;
        this.events = events;
        this.users = users;
        this.rules = rules;
    }

    public ClaimResponse submit(String memberEmail, SubmitClaimRequest req) {
        User member = user(memberEmail);
        Claim claim = claims.save(new Claim(member, req.type(), req.serviceDate(), req.amount(), req.description()));
        events.save(new ClaimEvent(claim, null, ClaimStatus.SUBMITTED, memberEmail, null));
        return ClaimResponse.of(claim);
    }

    @Transactional(readOnly = true)
    public Page<ClaimResponse> list(String email, ClaimStatus status, Pageable pageable) {
        User caller = user(email);
        Page<Claim> page;
        if (caller.getRole() == Role.MEMBER) {
            page = status == null ? claims.findByMember(caller, pageable)
                                  : claims.findByMemberAndStatus(caller, status, pageable);
        } else {
            page = status == null ? claims.findAll(pageable) : claims.findByStatus(status, pageable);
        }
        return page.map(ClaimResponse::of);
    }

    @Transactional(readOnly = true)
    public ClaimResponse get(String email, Long id) {
        return ClaimResponse.of(visibleClaim(email, id));
    }

    @Transactional(readOnly = true)
    public List<ClaimEventResponse> history(String email, Long id) {
        Claim claim = visibleClaim(email, id);
        return events.findByClaimIdOrderByCreatedAtAscIdAsc(claim.getId()).stream()
                .map(ClaimEventResponse::of).toList();
    }

    public ClaimResponse cancel(String email, Long id) {
        Claim claim = visibleClaim(email, id);
        if (!claim.getMember().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Only the member can cancel a claim");
        }
        return transition(claim, ClaimStatus.CANCELLED, email, null);
    }

    public ClaimResponse startReview(String adjusterEmail, Long id) {
        return transition(find(id), ClaimStatus.UNDER_REVIEW, adjusterEmail, null);
    }

    public ClaimResponse approve(String adjusterEmail, Long id, String note) {
        Claim claim = find(id);
        if (claim.getStatus() != ClaimStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot move a claim from " + claim.getStatus() + " to APPROVED");
        }
        CoverageRule rule = rules.findByClaimType(claim.getType())
                .orElseThrow(() -> new IllegalStateException("No coverage rule for " + claim.getType()));
        BigDecimal reimbursement = ReimbursementCalculator.compute(
                claim.getAmount(), rule.getCoverageRate(), rule.getPerClaimCap(), remainingAllowance(claim));
        ClaimStatus from = claim.getStatus();
        claim.approve(reimbursement, note);
        events.save(new ClaimEvent(claim, from, ClaimStatus.APPROVED, adjusterEmail,
                note == null ? "Reimbursement " + reimbursement : note));
        return ClaimResponse.of(claim);
    }

    public ClaimResponse reject(String adjusterEmail, Long id, String reason) {
        Claim claim = find(id);
        ClaimStatus from = claim.getStatus();
        claim.reject(reason);
        events.save(new ClaimEvent(claim, from, ClaimStatus.REJECTED, adjusterEmail, reason));
        return ClaimResponse.of(claim);
    }

    public ClaimResponse markPaid(String adminEmail, Long id) {
        return transition(find(id), ClaimStatus.PAID, adminEmail, null);
    }

    private BigDecimal remainingAllowance(Claim claim) {
        LocalDate date = claim.getServiceDate();
        LocalDate from = LocalDate.of(date.getYear(), 1, 1);
        LocalDate to = LocalDate.of(date.getYear(), 12, 31);
        BigDecimal used = claims.sumApproved(claim.getMember(), COUNTED, from, to);
        return claim.getMember().getAnnualLimit().subtract(used);
    }

    private ClaimResponse transition(Claim claim, ClaimStatus next, String actor, String note) {
        ClaimStatus from = claim.getStatus();
        claim.moveTo(next);
        events.save(new ClaimEvent(claim, from, next, actor, note));
        return ClaimResponse.of(claim);
    }

    private Claim visibleClaim(String email, Long id) {
        User caller = user(email);
        Claim claim = find(id);
        boolean owner = claim.getMember().getId().equals(caller.getId());
        if (caller.getRole() == Role.MEMBER && !owner) {
            // do not reveal that the claim exists
            throw new NotFoundException("Claim " + id + " not found");
        }
        return claim;
    }

    private Claim find(Long id) {
        return claims.findById(id).orElseThrow(() -> new NotFoundException("Claim " + id + " not found"));
    }

    private User user(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
