package com.slotledger.fairness.domain;

import com.slotledger.common.domain.BaseEntity;
import com.slotledger.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_logs")
public class AuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id")
    private User actorUser;

    @Column(name = "entity_type", nullable = false, length = 64)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(columnDefinition = "TEXT")
    private String details;

    protected AuditLog() {
    }

    public AuditLog(User actorUser, String entityType, Long entityId, String action, String requestId, String details) {
        this.actorUser = actorUser;
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.requestId = requestId;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public User getActorUser() {
        return actorUser;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getAction() {
        return action;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getDetails() {
        return details;
    }
}
