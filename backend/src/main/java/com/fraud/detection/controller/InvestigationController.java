package com.fraud.detection.controller;

import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.dto.cases.AvailableProviderDto;
import com.fraud.detection.dto.cases.BatchCaseAssignmentRequest;
import com.fraud.detection.dto.cases.BatchCaseAssignmentResult;
import com.fraud.detection.dto.cases.CaseAssignmentRequest;
import com.fraud.detection.dto.cases.CaseDetailDto;
import com.fraud.detection.dto.cases.CaseSummaryDto;
import com.fraud.detection.dto.cases.InvestigatorSelectDto;
import com.fraud.detection.dto.cases.NoteRequest;
import com.fraud.detection.dto.cases.ReportRequest;
import com.fraud.detection.dto.cases.ReviewRequest;
import com.fraud.detection.dto.cases.TimelineEventDto;
import com.fraud.detection.service.InvestigationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Case assignment and investigation workflow. Role restrictions are enforced at the
 * security layer and again inside {@link InvestigationService}.
 */
@RestController
@RequestMapping("/api/cases")
public class InvestigationController {

    private final InvestigationService investigationService;

    public InvestigationController(InvestigationService investigationService) {
        this.investigationService = investigationService;
    }

    @GetMapping
    public List<CaseSummaryDto> listCases(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long assigneeId) {
        return investigationService.listCases(status, assigneeId);
    }

    @GetMapping("/investigators")
    public List<InvestigatorSelectDto> listInvestigators() {
        return investigationService.listInvestigators();
    }

    @GetMapping("/analyses")
    public List<AnalysisSummaryDto> listCompletedAnalyses() {
        return investigationService.listCompletedAnalyses();
    }

    @GetMapping("/available")
    public List<AvailableProviderDto> listAvailableProviders(
            @RequestParam(required = false) String analysisId) {
        return investigationService.listAvailableProviders(analysisId);
    }

    @GetMapping("/{caseId}")
    public CaseDetailDto getCase(@PathVariable Long caseId) {
        return investigationService.getCase(caseId);
    }

    @GetMapping("/{caseId}/timeline")
    public List<TimelineEventDto> getTimeline(@PathVariable Long caseId) {
        return investigationService.getTimeline(caseId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CaseSummaryDto assignCase(@Valid @RequestBody CaseAssignmentRequest request) {
        return investigationService.assignCase(request);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchCaseAssignmentResult assignCasesBatch(
            @Valid @RequestBody BatchCaseAssignmentRequest request) {
        return investigationService.assignCasesBatch(request);
    }

    @DeleteMapping("/{caseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCase(@PathVariable Long caseId) {
        investigationService.deleteCase(caseId);
    }

    @PostMapping("/{caseId}/start")
    public CaseDetailDto startCase(@PathVariable Long caseId) {
        return investigationService.startCase(caseId);
    }

    @PostMapping("/{caseId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public CaseDetailDto addNote(@PathVariable Long caseId, @Valid @RequestBody NoteRequest request) {
        return investigationService.addNote(caseId, request);
    }

    @PostMapping("/{caseId}/report")
    public CaseDetailDto submitReport(@PathVariable Long caseId,
                                      @Valid @RequestBody ReportRequest request) {
        return investigationService.submitReport(caseId, request);
    }

    @PostMapping("/{caseId}/approve")
    public CaseDetailDto approveCase(@PathVariable Long caseId,
                                     @Valid @RequestBody(required = false) ReviewRequest request) {
        return investigationService.approveCase(caseId, request == null ? new ReviewRequest(null) : request);
    }

    @PostMapping("/{caseId}/reject")
    public CaseDetailDto rejectCase(@PathVariable Long caseId,
                                    @Valid @RequestBody(required = false) ReviewRequest request) {
        return investigationService.rejectCase(caseId, request == null ? new ReviewRequest(null) : request);
    }
}
