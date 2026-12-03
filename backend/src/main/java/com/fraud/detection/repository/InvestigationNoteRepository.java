package com.fraud.detection.repository;

import com.fraud.detection.entity.InvestigationCase;
import com.fraud.detection.entity.InvestigationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvestigationNoteRepository extends JpaRepository<InvestigationNote, Long> {

    List<InvestigationNote> findByInvestigationCaseOrderByCreatedAtAsc(InvestigationCase investigationCase);

    void deleteByInvestigationCase(InvestigationCase investigationCase);
}
