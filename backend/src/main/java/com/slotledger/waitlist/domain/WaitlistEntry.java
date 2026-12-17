package com.slotledger.waitlist.domain;

import com.slotledger.common.domain.BaseEntity;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "waitlist_entries")
public class WaitlistEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SlotStatus status;

    @Column(name = "fairness_score", nullable = false, precision = 10, scale = 4)
    private BigDecimal fairnessScore = BigDecimal.ZERO;

    @Column(name = "position_hint")
    private Integer positionHint;

    @Column(name = "promoted_at")
    private Instant promotedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    protected WaitlistEntry() {
    }

    public WaitlistEntry(TimeSlot timeSlot, User user, SlotStatus status, BigDecimal fairnessScore) {
        this.timeSlot = timeSlot;
        this.user = user;
        this.status = status;
        this.fairnessScore = fairnessScore == null ? BigDecimal.ZERO : fairnessScore;
    }

    public Long getId() {
        return id;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public User getUser() {
        return user;
    }

    public SlotStatus getStatus() {
        return status;
    }

    public void setStatus(SlotStatus status) {
        this.status = status;
    }

    public BigDecimal getFairnessScore() {
        return fairnessScore;
    }

    public void setFairnessScore(BigDecimal fairnessScore) {
        this.fairnessScore = fairnessScore;
    }

    public Integer getPositionHint() {
        return positionHint;
    }

    public void setPositionHint(Integer positionHint) {
        this.positionHint = positionHint;
    }

    public Instant getPromotedAt() {
        return promotedAt;
    }

    public void setPromotedAt(Instant promotedAt) {
        this.promotedAt = promotedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
}
