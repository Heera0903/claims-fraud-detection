package com.fraud.detection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A provider (from a completed analysis run) assigned to an investigator by a manager.
 */
@Entity
@Table(name = "investigation_cases", uniqueConstraints = {
        @UniqueConstraint(name = "uk_case_analysis_provider", columnNames = {"analysis_id", "provider_id"})
}, indexes = {
        @Index(name = "idx_case_assignee", columnList = "assigned_to_id"),
        @Index(name = "idx_case_status", columnList = "status"),
        @Index(name = "idx_case_assigned_at", columnList = "assigned_at")
})
@Getter
@Setter
@NoArgsConstructor
public class InvestigationCase {

    public enum Status {
        ASSIGNED,
        IN_PROGRESS,
        SUBMITTED,
        APPROVED,
        REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "analysis_id", nullable = false, length = 40)
    private String analysisId;

    @Column(name = "provider_id", nullable = false, length = 50)
    private String providerId;

    @Column(name = "fraud_probability")
    private Double fraudProbability;

    @Column(name = "risk_score")
    private Double riskScore;

    @Column(name = "prediction", length = 20)
    private String prediction;

    @Column(name = "risk_level", length = 10)
    private String riskLevel;

    @Column(name = "assigned_by_id")
    private Long assignedById;

    @Column(name = "assigned_by_name", length = 50)
    private String assignedByName;

    @Column(name = "assigned_to_id", nullable = false)
    private Long assignedToId;

    @Column(name = "assigned_to_name", length = 50)
    private String assignedToName;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        assignedAt = now;
        updatedAt = now;
        if (status == null) {
            status = Status.ASSIGNED.name();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
        if ((Status.APPROVED.name().equals(status) || Status.REJECTED.name().equals(status))
                && completedAt == null) {
            completedAt = Instant.now();
        }
    }
}
