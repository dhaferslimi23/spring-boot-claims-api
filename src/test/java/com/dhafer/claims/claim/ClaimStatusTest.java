package com.dhafer.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ClaimStatusTest {

    @Test
    void happyPathIsAllowed() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.APPROVED)).isTrue();
        assertThat(ClaimStatus.APPROVED.canMoveTo(ClaimStatus.PAID)).isTrue();
    }

    @Test
    void cannotSkipReviewOrPayBeforeApproval() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.APPROVED)).isFalse();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.PAID)).isFalse();
    }

    @Test
    void finalStatesHaveNoExit() {
        for (ClaimStatus s : new ClaimStatus[] {ClaimStatus.REJECTED, ClaimStatus.PAID, ClaimStatus.CANCELLED}) {
            assertThat(s.allowedNext()).isEmpty();
        }
    }

    @Test
    void memberCanOnlyCancelBeforeReview() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.CANCELLED)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.CANCELLED)).isFalse();
    }
}
