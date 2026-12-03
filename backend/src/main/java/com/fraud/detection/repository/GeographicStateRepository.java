package com.fraud.detection.repository;

import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicStateRow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeographicStateRepository extends JpaRepository<GeographicStateRow, Long> {

    List<GeographicStateRow> findByAnalysisRunOrderByClaimCountDesc(AnalysisRun analysisRun);
}
