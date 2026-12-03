package com.fraud.detection.repository;

import com.fraud.detection.entity.InvestigationCase;
import com.fraud.detection.entity.InvestigationReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvestigationReportRepository extends JpaRepository<InvestigationReport, Long> {

    Optional<InvestigationReport> findByInvestigationCase(InvestigationCase investigationCase);

    void deleteByInvestigationCase(InvestigationCase investigationCase);
}
