package com.dhafer.claims.claim;

import java.util.EnumSet;
import java.util.Set;

/** Claim lifecycle. SUBMITTED -> UNDER_REVIEW -> APPROVED | REJECTED, APPROVED -> PAID. */
public enum ClaimStatus {
    SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, PAID, CANCELLED;

    public Set<ClaimStatus> allowedNext() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, CANCELLED);
            case UNDER_REVIEW -> EnumSet.of(APPROVED, REJECTED);
            case APPROVED -> EnumSet.of(PAID);
            case REJECTED, PAID, CANCELLED -> EnumSet.noneOf(ClaimStatus.class);
        };
    }

    public boolean canMoveTo(ClaimStatus next) {
        return allowedNext().contains(next);
    }
}
