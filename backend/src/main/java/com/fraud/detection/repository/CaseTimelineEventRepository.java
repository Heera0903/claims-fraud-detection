package com.fraud.detection.repository;

import com.fraud.detection.entity.CaseTimelineEvent;
import com.fraud.detection.entity.InvestigationCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseTimelineEventRepository extends JpaRepository<CaseTimelineEvent, Long> {

    List<CaseTimelineEvent> findByInvestigationCaseOrderByCreatedAtAsc(InvestigationCase investigationCase);

    void deleteByInvestigationCase(InvestigationCase investigationCase);
}
