package fr.stageflow.lite.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class StatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private Long entityId;
    @Column(nullable = false)
    private String oldStatus;
    @Column(nullable = false)
    private String newStatus;
    @Column(nullable = false)
    private String changedBy;
    @Column(nullable = false)
    private Instant changedAt;

    protected StatusHistory() {}

    public StatusHistory(String entityType, Long entityId, String oldStatus, String newStatus,
                         String changedBy, Instant changedAt) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public String getEntityType() { return entityType; }
    public Long getEntityId() { return entityId; }
    public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    public String getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }
}
