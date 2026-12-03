package com.fraud.detection.repository;

import com.fraud.detection.entity.InvestigationCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvestigationCaseRepository extends JpaRepository<InvestigationCase, Long> {

    List<InvestigationCase> findByAssignedToIdOrderByAssignedAtDesc(Long assignedToId);

    List<InvestigationCase> findByAssignedToIdAndStatusOrderByAssignedAtDesc(Long assignedToId, String status);

    List<InvestigationCase> findAllByOrderByAssignedAtDesc();

    List<InvestigationCase> findByStatusOrderByAssignedAtDesc(String status);

    List<InvestigationCase> findByAnalysisIdOrderByAssignedAtDesc(String analysisId);

    Optional<InvestigationCase> findByAnalysisIdAndProviderId(String analysisId, String providerId);

    long countByAssignedToId(Long assignedToId);

    long countByAssignedToIdAndStatusIn(Long assignedToId, java.util.Collection<String> statuses);
}
