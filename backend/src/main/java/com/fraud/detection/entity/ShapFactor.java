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
@Table(name = "shap_factors", indexes = {
        @Index(name = "idx_shap_run", columnList = "analysis_run_id")
})
@Getter
@Setter
@NoArgsConstructor
public class ShapFactor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_run_id", nullable = false)
    private AnalysisRun analysisRun;

    @Column(name = "provider_id", nullable = false, length = 50)
    private String providerId;

    @Column(name = "feature_name", nullable = false, length = 80)
    private String featureName;

    @Column(name = "feature_value")
    private Double featureValue;

    @Column(name = "shap_value")
    private Double shapValue;

    @Column(name = "impact", nullable = false, length = 60)
    private String impact;
}
