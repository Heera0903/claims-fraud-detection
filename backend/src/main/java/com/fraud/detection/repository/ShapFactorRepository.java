package com.fraud.detection.repository;

import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.ShapFactor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShapFactorRepository extends JpaRepository<ShapFactor, Long> {

    List<ShapFactor> findByAnalysisRunOrderByShapValueDesc(AnalysisRun analysisRun);

    List<ShapFactor> findByAnalysisRunAndProviderIdOrderByShapValueDesc(AnalysisRun analysisRun,
                                                                       String providerId);
}
