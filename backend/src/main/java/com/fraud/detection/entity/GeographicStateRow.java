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
@Table(name = "geographic_state_summary", indexes = {
        @Index(name = "idx_geo_state_run", columnList = "analysis_run_id")
})
@Getter
@Setter
@NoArgsConstructor
public class GeographicStateRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_run_id", nullable = false)
    private AnalysisRun analysisRun;

    @Column(name = "state", nullable = false, length = 10)
    private String state;

    @Column(name = "claim_count")
    private Long claimCount;

    @Column(name = "inpatient_claims")
    private Long inpatientClaims;

    @Column(name = "outpatient_claims")
    private Long outpatientClaims;

    @Column(name = "unique_beneficiaries")
    private Long uniqueBeneficiaries;

    @Column(name = "unique_providers")
    private Long uniqueProviders;

    @Column(name = "total_reimbursement")
    private Double totalReimbursement;

    @Column(name = "high_risk_provider_claims")
    private Long highRiskProviderClaims;

    @Column(name = "high_risk_providers")
    private Long highRiskProviders;
}
