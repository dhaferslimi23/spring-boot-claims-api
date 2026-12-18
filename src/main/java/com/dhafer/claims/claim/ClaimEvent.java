package com.dhafer.claims.claim;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Audit trail entry: one row per status change. */
@Entity
@Table(name = "claim_event")
public class ClaimEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private ClaimStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private ClaimStatus toStatus;

    @Column(name = "actor_email", nullable = false)
    private String actorEmail;

    @Column(length = 1000)
    private String note;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ClaimEvent() {}

    public ClaimEvent(Claim claim, ClaimStatus from, ClaimStatus to, String actorEmail, String note) {
        this.claim = claim;
        this.fromStatus = from;
        this.toStatus = to;
        this.actorEmail = actorEmail;
        this.note = note;
    }

    public ClaimStatus getFromStatus() { return fromStatus; }
    public ClaimStatus getToStatus() { return toStatus; }
    public String getActorEmail() { return actorEmail; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
