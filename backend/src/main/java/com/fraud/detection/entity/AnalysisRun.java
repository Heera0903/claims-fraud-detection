package com.fraud.detection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "analysis_runs", indexes = {
        @Index(name = "idx_analysis_status", columnList = "status"),
        @Index(name = "idx_analysis_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class AnalysisRun {

    public enum Mode {
        FULL,
        QUICK
    }

    public enum Status {
        PENDING,
        PROCESSING,
        COMPLETED,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "analysis_id", nullable = false, unique = true, length = 40)
    private String analysisId;

    @Column(name = "mode", nullable = false, length = 20)
    private String mode;

    @Column(name = "status", nullable = false, length = 15)
    private String status;

    @Column(name = "initiated_by", nullable = false, length = 50)
    private String initiatedBy;

    @Column(name = "rows_processed")
    private Integer rowsProcessed;

    @Column(name = "feature_count")
    private Integer featureCount;

    @Column(name = "threshold")
    private Double threshold;

    @Column(name = "fraud_count")
    private Integer fraudCount;

    @Column(name = "not_fraud_count")
    private Integer notFraudCount;

    @Column(name = "high_risk_count")
    private Integer highRiskCount;

    @Column(name = "medium_risk_count")
    private Integer mediumRiskCount;

    @Column(name = "low_risk_count")
    private Integer lowRiskCount;

    @Column(name = "top_risk_provider_id", length = 50)
    private String topRiskProviderId;

    @Lob
    @Column(name = "geographic_metadata", columnDefinition = "LONGTEXT")
    private String geographicMetadataJson;

    @Lob
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (status == null) {
            status = Status.PENDING.name();
        }
    }

    @PreUpdate
    void onUpdate() {
        if (Status.COMPLETED.name().equals(status) || Status.FAILED.name().equals(status)) {
            if (completedAt == null) {
                completedAt = Instant.now();
            }
        }
    }
}
