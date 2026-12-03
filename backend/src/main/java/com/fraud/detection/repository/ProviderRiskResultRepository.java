package com.fraud.detection.repository;

import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.ProviderRiskResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProviderRiskResultRepository extends JpaRepository<ProviderRiskResult, Long> {

    List<ProviderRiskResult> findByAnalysisRunOrderByRiskScoreDesc(AnalysisRun analysisRun);

    Optional<ProviderRiskResult> findByAnalysisRunAndProviderId(AnalysisRun analysisRun, String providerId);

    boolean existsByProviderId(String providerId);

    @Query("select distinct p.providerId from ProviderRiskResult p order by p.providerId")
    List<String> findDistinctProviderIds();

    Page<ProviderRiskResult> findByAnalysisRunAndProviderIdContaining(AnalysisRun analysisRun,
                                                                      String providerId, Pageable pageable);

    Page<ProviderRiskResult> findByAnalysisRunAndProviderIdContainingAndRiskLevel(
            AnalysisRun analysisRun, String providerId, String riskLevel, Pageable pageable);

    Page<ProviderRiskResult> findByAnalysisRunAndRiskLevel(
            AnalysisRun analysisRun, String riskLevel, Pageable pageable);

    Page<ProviderRiskResult> findByAnalysisRun(AnalysisRun analysisRun, Pageable pageable);

    long countByAnalysisRun(AnalysisRun analysisRun);
}
