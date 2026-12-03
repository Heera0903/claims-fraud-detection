package com.fraud.detection.repository;

import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicCountyRow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeographicCountyRepository extends JpaRepository<GeographicCountyRow, Long> {

    List<GeographicCountyRow> findByAnalysisRunOrderByClaimCountDesc(AnalysisRun analysisRun);
}
