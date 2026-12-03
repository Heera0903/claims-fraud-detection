package com.fraud.detection.repository;

import com.fraud.detection.entity.AnalysisRun;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, Long> {

    Optional<AnalysisRun> findByAnalysisId(String analysisId);

    List<AnalysisRun> findAllByOrderByCreatedAtDesc();

    Optional<AnalysisRun> findFirstByStatusOrderByCreatedAtDesc(String status);

    List<AnalysisRun> findByModeOrderByCreatedAtDesc(String mode);

    @Query("select r from AnalysisRun r where r.status = :status "
            + "and r.geographicMetadataJson is not null and r.geographicMetadataJson <> '' "
            + "order by r.createdAt desc")
    List<AnalysisRun> findWithGeographyByStatus(@Param("status") String status, Pageable pageable);
}
