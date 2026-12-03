package com.fraud.detection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "provider_risk_results", indexes = {
        @Index(name = "idx_provider_result_run", columnList = "analysis_run_id"),
        @Index(name = "idx_provider_result_provider", columnList = "provider_id")
})
@Getter
@Setter
@NoArgsConstructor
public class ProviderRiskResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_run_id", nullable = false)
    private AnalysisRun analysisRun;

    @Column(name = "provider_id", nullable = false, length = 50)
    private String providerId;

    @Column(name = "fraud_probability", nullable = false)
    private Double fraudProbability;

    @Column(name = "risk_score", nullable = false)
    private Double riskScore;

    @Column(name = "prediction", nullable = false, length = 20)
    private String prediction;

    @Column(name = "risk_level", nullable = false, length = 10)
    private String riskLevel;
}
