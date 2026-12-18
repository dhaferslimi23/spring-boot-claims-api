package com.dhafer.claims.claim;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ClaimDtos {
    private ClaimDtos() {}

    public record SubmitClaimRequest(
            @NotNull ClaimType type,
            @NotNull @PastOrPresent LocalDate serviceDate,
            @NotNull @Positive @DecimalMax("1000000") BigDecimal amount,
            @Size(max = 1000) String description) {}

    public record DecisionRequest(@Size(max = 1000) String note) {}

    public record RejectRequest(@NotBlank @Size(max = 1000) String reason) {}

    public record ClaimResponse(Long id, String memberEmail, ClaimType type, LocalDate serviceDate,
                                BigDecimal amount, String description, ClaimStatus status,
                                BigDecimal approvedAmount, String decisionNote,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
        static ClaimResponse of(Claim c) {
            return new ClaimResponse(c.getId(), c.getMember().getEmail(), c.getType(), c.getServiceDate(),
                    c.getAmount(), c.getDescription(), c.getStatus(), c.getApprovedAmount(),
                    c.getDecisionNote(), c.getCreatedAt(), c.getUpdatedAt());
        }
    }

    public record ClaimEventResponse(ClaimStatus from, ClaimStatus to, String actor, String note,
                                     LocalDateTime at) {
        static ClaimEventResponse of(ClaimEvent e) {
            return new ClaimEventResponse(e.getFromStatus(), e.getToStatus(), e.getActorEmail(),
                    e.getNote(), e.getCreatedAt());
        }
    }
}
