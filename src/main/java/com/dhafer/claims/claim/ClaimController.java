package com.dhafer.claims.claim;

import com.dhafer.claims.claim.ClaimDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {
    private final ClaimService service;

    public ClaimController(ClaimService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MEMBER')")
    public ClaimResponse submit(Authentication auth, @Valid @RequestBody SubmitClaimRequest req) {
        return service.submit(auth.getName(), req);
    }

    @GetMapping
    public Page<ClaimResponse> list(Authentication auth, @RequestParam(required = false) ClaimStatus status,
                                    @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return service.list(auth.getName(), status, pageable);
    }

    @GetMapping("/{id}")
    public ClaimResponse get(Authentication auth, @PathVariable Long id) {
        return service.get(auth.getName(), id);
    }

    @GetMapping("/{id}/history")
    public List<ClaimEventResponse> history(Authentication auth, @PathVariable Long id) {
        return service.history(auth.getName(), id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('MEMBER')")
    public ClaimResponse cancel(Authentication auth, @PathVariable Long id) {
        return service.cancel(auth.getName(), id);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADJUSTER','ADMIN')")
    public ClaimResponse startReview(Authentication auth, @PathVariable Long id) {
        return service.startReview(auth.getName(), id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADJUSTER','ADMIN')")
    public ClaimResponse approve(Authentication auth, @PathVariable Long id,
                                 @Valid @RequestBody(required = false) DecisionRequest req) {
        return service.approve(auth.getName(), id, req == null ? null : req.note());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADJUSTER','ADMIN')")
    public ClaimResponse reject(Authentication auth, @PathVariable Long id, @Valid @RequestBody RejectRequest req) {
        return service.reject(auth.getName(), id, req.reason());
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public ClaimResponse pay(Authentication auth, @PathVariable Long id) {
        return service.markPaid(auth.getName(), id);
    }
}
