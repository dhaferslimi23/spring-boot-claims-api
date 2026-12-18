package com.dhafer.claims.claim;

import com.dhafer.claims.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "claim")
public class Claim {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private User member;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType type;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    @Column(name = "approved_amount", precision = 12, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Claim() {}

    public Claim(User member, ClaimType type, LocalDate serviceDate, BigDecimal amount, String description) {
        this.member = member;
        this.type = type;
        this.serviceDate = serviceDate;
        this.amount = amount;
        this.description = description;
    }

    /** Moves the claim to the next status, enforcing the allowed transitions. */
    public void moveTo(ClaimStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("Cannot move a claim from " + status + " to " + next);
        }
        this.status = next;
        this.updatedAt = LocalDateTime.now();
    }

    public void approve(BigDecimal reimbursement, String note) {
        moveTo(ClaimStatus.APPROVED);
        this.approvedAmount = reimbursement;
        this.decisionNote = note;
    }

    public void reject(String reason) {
        moveTo(ClaimStatus.REJECTED);
        this.decisionNote = reason;
    }

    public Long getId() { return id; }
    public User getMember() { return member; }
    public ClaimType getType() { return type; }
    public LocalDate getServiceDate() { return serviceDate; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public ClaimStatus getStatus() { return status; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public String getDecisionNote() { return decisionNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
