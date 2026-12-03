package com.fraud.detection.service;

import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.dto.cases.AvailableProviderDto;
import com.fraud.detection.dto.cases.BatchCaseAssignmentRequest;
import com.fraud.detection.dto.cases.BatchCaseAssignmentResult;
import com.fraud.detection.dto.cases.CaseAssignmentRequest;
import com.fraud.detection.dto.cases.CaseDetailDto;
import com.fraud.detection.dto.cases.CaseNoteDto;
import com.fraud.detection.dto.cases.CaseSummaryDto;
import com.fraud.detection.dto.cases.InvestigatorSelectDto;
import com.fraud.detection.dto.cases.NoteRequest;
import com.fraud.detection.dto.cases.ReportRequest;
import com.fraud.detection.dto.cases.ReviewRequest;
import com.fraud.detection.dto.cases.TimelineEventDto;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.CaseTimelineEvent;
import com.fraud.detection.entity.InvestigationCase;
import com.fraud.detection.entity.InvestigationNote;
import com.fraud.detection.entity.InvestigationReport;
import com.fraud.detection.entity.Notification;
import com.fraud.detection.entity.ProviderRiskResult;
import com.fraud.detection.entity.ShapFactor;
import com.fraud.detection.entity.User;
import com.fraud.detection.entity.UserActivity;
import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.AnalysisRunRepository;
import com.fraud.detection.repository.CaseTimelineEventRepository;
import com.fraud.detection.repository.InvestigationCaseRepository;
import com.fraud.detection.repository.InvestigationNoteRepository;
import com.fraud.detection.repository.InvestigationReportRepository;
import com.fraud.detection.repository.ProviderRiskResultRepository;
import com.fraud.detection.repository.ShapFactorRepository;
import com.fraud.detection.repository.UserActivityRepository;
import com.fraud.detection.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class InvestigationService {

    private final InvestigationCaseRepository caseRepository;
    private final InvestigationNoteRepository noteRepository;
    private final InvestigationReportRepository reportRepository;
    private final UserActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final ProviderRiskResultRepository providerRiskResultRepository;
    private final CaseTimelineEventRepository timelineRepository;
    private final NotificationService notificationService;
    private final ShapFactorRepository shapFactorRepository;

    public InvestigationService(InvestigationCaseRepository caseRepository,
                                InvestigationNoteRepository noteRepository,
                                InvestigationReportRepository reportRepository,
                                UserActivityRepository activityRepository,
                                UserRepository userRepository,
                                AnalysisRunRepository analysisRunRepository,
                                ProviderRiskResultRepository providerRiskResultRepository,
                                CaseTimelineEventRepository timelineRepository,
                                NotificationService notificationService,
                                ShapFactorRepository shapFactorRepository) {
        this.caseRepository = caseRepository;
        this.noteRepository = noteRepository;
        this.reportRepository = reportRepository;
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.providerRiskResultRepository = providerRiskResultRepository;
        this.timelineRepository = timelineRepository;
        this.notificationService = notificationService;
        this.shapFactorRepository = shapFactorRepository;
    }

    // ---------------------------------------------------------------
    // Read operations
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CaseSummaryDto> listCases(String status, Long assigneeId) {
        User current = currentUser();
        if (current == null) {
            return List.of();
        }

        if (current.getRole() == User.Role.INVESTIGATOR) {
            Long id = current.getId();
            if (StringUtils.hasText(status)) {
                return caseRepository.findByAssignedToIdAndStatusOrderByAssignedAtDesc(id, status.toUpperCase())
                        .stream().map(CaseSummaryDto::from).toList();
            }
            return caseRepository.findByAssignedToIdOrderByAssignedAtDesc(id)
                    .stream().map(CaseSummaryDto::from).toList();
        }

        if (current.getRole() == User.Role.MANAGER) {
            Set<Long> teamIds = new HashSet<>(
                    userRepository.findByManagerIdAndEnabledTrue(current.getId()).stream()
                            .map(User::getId).toList());
            return caseRepository.findAllByOrderByAssignedAtDesc().stream()
                    .filter(c -> teamIds.contains(c.getAssignedToId()))
                    .filter(c -> !StringUtils.hasText(status) || c.getStatus().equalsIgnoreCase(status))
                    .filter(c -> assigneeId == null || c.getAssignedToId().equals(assigneeId))
                    .map(CaseSummaryDto::from)
                    .toList();
        }

        if (StringUtils.hasText(status) && assigneeId != null) {
            return caseRepository.findByAssignedToIdAndStatusOrderByAssignedAtDesc(
                            assigneeId, status.toUpperCase())
                    .stream().map(CaseSummaryDto::from).toList();
        }
        if (StringUtils.hasText(status)) {
            return caseRepository.findByStatusOrderByAssignedAtDesc(status.toUpperCase())
                    .stream().map(CaseSummaryDto::from).toList();
        }
        if (assigneeId != null) {
            return caseRepository.findByAssignedToIdOrderByAssignedAtDesc(assigneeId)
                    .stream().map(CaseSummaryDto::from).toList();
        }
        return caseRepository.findAllByOrderByAssignedAtDesc()
                .stream().map(CaseSummaryDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InvestigatorSelectDto> listInvestigators() {
        User current = requireManagerOrAdmin(currentUser());
        if (current.getRole() == User.Role.MANAGER) {
            return userRepository.findByManagerIdAndEnabledTrue(current.getId()).stream()
                    .map(InvestigatorSelectDto::from)
                    .toList();
        }
        return userRepository.findByRoleAndEnabledTrue(User.Role.INVESTIGATOR).stream()
                .map(InvestigatorSelectDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnalysisSummaryDto> listCompletedAnalyses() {
        requireManagerOrAdmin(currentUser());
        return analysisRunRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(run -> AnalysisRun.Status.COMPLETED.name().equals(run.getStatus()))
                .map(AnalysisSummaryDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AvailableProviderDto> listAvailableProviders(String analysisId) {
        requireManagerOrAdmin(currentUser());
        AnalysisRun run = resolveCompletedAnalysis(analysisId);
        if (run == null) {
            return List.of();
        }

        Set<String> assigned = new HashSet<>();
        for (InvestigationCase c : caseRepository.findByAnalysisIdOrderByAssignedAtDesc(run.getAnalysisId())) {
            assigned.add(c.getProviderId());
        }

        return providerRiskResultRepository.findByAnalysisRunOrderByRiskScoreDesc(run).stream()
                .filter(r -> !assigned.contains(r.getProviderId()))
                .map(r -> AvailableProviderDto.from(run.getAnalysisId(), r, run.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public CaseDetailDto getCase(Long caseId) {
        InvestigationCase investigationCase = requireCase(caseId);
        User current = currentUser();
        requireManagerAdminOrOwner(investigationCase, current);

        return toDetail(investigationCase);
    }

    @Transactional(readOnly = true)
    public List<TimelineEventDto> getTimeline(Long caseId) {
        InvestigationCase investigationCase = requireCase(caseId);
        User current = currentUser();
        requireManagerAdminOrOwner(investigationCase, current);

        List<TimelineEventDto> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (CaseTimelineEvent stored : timelineRepository
                .findByInvestigationCaseOrderByCreatedAtAsc(investigationCase)) {
            result.add(TimelineEventDto.from(stored));
            seen.add(key(stored.getEventType(), stored.getCreatedAt()));
        }

        if (investigationCase.getAssignedAt() != null
                && seen.add(key(CaseTimelineEvent.Type.CASE_ASSIGNED.name(), investigationCase.getAssignedAt()))) {
            result.add(new TimelineEventDto(null, CaseTimelineEvent.Type.CASE_ASSIGNED.name(),
                    "Case assigned",
                    "Case assigned to " + investigationCase.getAssignedToName() + " by "
                            + investigationCase.getAssignedByName() + ".",
                    investigationCase.getAssignedByName(), investigationCase.getAssignedAt()));
        }

        for (InvestigationNote note : noteRepository.findByInvestigationCaseOrderByCreatedAtAsc(investigationCase)) {
            if (seen.add(key(CaseTimelineEvent.Type.NOTE_ADDED.name(), note.getCreatedAt()))) {
                result.add(new TimelineEventDto(null, CaseTimelineEvent.Type.NOTE_ADDED.name(),
                        "Note added",
                        "Investigation note added by " + note.getAuthorName() + ".",
                        note.getAuthorName(), note.getCreatedAt()));
            }
        }

        InvestigationReport report = reportRepository.findByInvestigationCase(investigationCase).orElse(null);
        if (report != null) {
            if (report.getSubmittedAt() != null
                    && seen.add(key(CaseTimelineEvent.Type.REPORT_SUBMITTED.name(), report.getSubmittedAt()))) {
                result.add(new TimelineEventDto(null, CaseTimelineEvent.Type.REPORT_SUBMITTED.name(),
                        "Report submitted",
                        "Investigation report submitted by " + report.getSubmittedByName() + ".",
                        report.getSubmittedByName(), report.getSubmittedAt()));
            }
            if (report.getReviewedAt() != null) {
                boolean approved = InvestigationReport.Decision.APPROVED.name().equals(report.getDecision());
                String type = approved ? CaseTimelineEvent.Type.REPORT_APPROVED.name()
                        : CaseTimelineEvent.Type.REPORT_REJECTED.name();
                String label = approved ? "Report approved" : "Report rejected";
                if (seen.add(key(type, report.getReviewedAt()))) {
                    result.add(new TimelineEventDto(null, type, label,
                            label + " by " + report.getReviewedByName() + ".",
                            report.getReviewedByName(), report.getReviewedAt()));
                }
            }
        }

        result.sort(Comparator.comparing(TimelineEventDto::createdAt));
        return result;
    }

    // ---------------------------------------------------------------
    // Write operations
    // ---------------------------------------------------------------

    @Transactional
    public CaseSummaryDto assignCase(CaseAssignmentRequest request) {
        User manager = requireManagerOrAdmin(currentUser());

        AnalysisRun run = resolveCompletedAnalysis(request.analysisId());
        if (run == null) {
            throw new BadRequestException("No completed analysis available for the given analysisId.");
        }

        ProviderRiskResult provider = providerRiskResultRepository
                .findByAnalysisRunAndProviderId(run, request.providerId())
                .orElseThrow(() -> new BadRequestException(
                        "Provider '" + request.providerId() + "' was not found in analysis "
                                + run.getAnalysisId() + "."));

        if (caseRepository.findByAnalysisIdAndProviderId(run.getAnalysisId(), request.providerId()).isPresent()) {
            throw new BadRequestException(
                    "Provider '" + request.providerId() + "' is already assigned to an investigator.");
        }

        User investigator = resolveInvestigator(request.assignedToId(), manager);

        return createCase(run, provider, manager, investigator);
    }

    @Transactional
    public BatchCaseAssignmentResult assignCasesBatch(BatchCaseAssignmentRequest request) {
        User manager = requireManagerOrAdmin(currentUser());

        AnalysisRun run = resolveCompletedAnalysis(request.analysisId());
        if (run == null) {
            throw new BadRequestException("No completed analysis available for the given analysisId.");
        }

        User investigator = resolveInvestigator(request.assignedToId(), manager);

        List<String> requested = new ArrayList<>();
        for (String providerId : request.providerIds()) {
            if (StringUtils.hasText(providerId)) {
                String trimmed = providerId.trim();
                if (!requested.contains(trimmed)) {
                    requested.add(trimmed);
                }
            }
        }

        List<CaseSummaryDto> created = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (String providerId : requested) {
            ProviderRiskResult provider = providerRiskResultRepository
                    .findByAnalysisRunAndProviderId(run, providerId).orElse(null);
            if (provider == null) {
                skipped.add(providerId);
                continue;
            }
            if (caseRepository.findByAnalysisIdAndProviderId(run.getAnalysisId(), providerId).isPresent()) {
                skipped.add(providerId);
                continue;
            }
            created.add(createCase(run, provider, manager, investigator));
        }

        if (created.isEmpty()) {
            throw new BadRequestException("No new cases were created. All selected providers are either "
                    + "already assigned or not present in the selected analysis.");
        }
        return new BatchCaseAssignmentResult(created, skipped);
    }

    @Transactional
    public void deleteCase(Long caseId) {
        User actor = requireManagerOrAdmin(currentUser());
        InvestigationCase investigationCase = requireCase(caseId);

        if (actor.getRole() == User.Role.MANAGER) {
            boolean onTeam = userRepository.findByManagerIdAndEnabledTrue(actor.getId()).stream()
                    .anyMatch(u -> u.getId().equals(investigationCase.getAssignedToId()));
            if (!onTeam) {
                throw new AccessDeniedException(
                        "You can only delete cases assigned to investigators on your team.");
            }
        }

        timelineRepository.deleteByInvestigationCase(investigationCase);
        noteRepository.deleteByInvestigationCase(investigationCase);
        reportRepository.deleteByInvestigationCase(investigationCase);
        caseRepository.delete(investigationCase);

        recordActivity(actor, UserActivity.Type.CASE_DELETED,
                "Deleted case for provider " + investigationCase.getProviderId()
                        + " (analysis " + investigationCase.getAnalysisId() + ").");

        if (investigationCase.getAssignedToId() != null) {
            notificationService.notify(investigationCase.getAssignedToId(), Notification.Type.CASE_REMOVED,
                    "Case removed",
                    "Case for provider " + investigationCase.getProviderId()
                            + " was removed by " + actor.getUsername() + ".");
        }
    }

    private User resolveInvestigator(Long assignedToId, User manager) {
        User investigator = userRepository.findById(assignedToId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Investigator not found: " + assignedToId));
        if (investigator.getRole() != User.Role.INVESTIGATOR || !investigator.isEnabled()) {
            throw new BadRequestException("The assigned user must be an enabled INVESTIGATOR.");
        }

        if (manager.getRole() == User.Role.MANAGER) {
            boolean onTeam = userRepository.findByManagerIdAndEnabledTrue(manager.getId()).stream()
                    .anyMatch(u -> u.getId().equals(investigator.getId()));
            if (!onTeam) {
                throw new BadRequestException(
                        "Investigator '" + investigator.getUsername() + "' is not part of your team.");
            }
        }
        return investigator;
    }

    private CaseSummaryDto createCase(AnalysisRun run, ProviderRiskResult provider,
                                      User manager, User investigator) {
        InvestigationCase investigationCase = new InvestigationCase();
        investigationCase.setAnalysisId(run.getAnalysisId());
        investigationCase.setProviderId(provider.getProviderId());
        investigationCase.setFraudProbability(provider.getFraudProbability());
        investigationCase.setRiskScore(provider.getRiskScore());
        investigationCase.setPrediction(provider.getPrediction());
        investigationCase.setRiskLevel(provider.getRiskLevel());
        investigationCase.setAssignedById(manager.getId());
        investigationCase.setAssignedByName(manager.getUsername());
        investigationCase.setAssignedToId(investigator.getId());
        investigationCase.setAssignedToName(investigator.getUsername());
        investigationCase.setStatus(InvestigationCase.Status.ASSIGNED.name());
        investigationCase = caseRepository.save(investigationCase);

        recordActivity(manager, UserActivity.Type.CASE_ASSIGNED,
                "Assigned provider " + provider.getProviderId() + " (analysis "
                        + run.getAnalysisId() + ") to " + investigator.getUsername() + ".");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.CASE_ASSIGNED,
                "Case assigned",
                "Case assigned to " + investigator.getUsername() + " by " + manager.getUsername() + ".",
                manager);

        notificationService.notify(investigator.getId(), Notification.Type.NEW_CASE_ASSIGNED,
                "New case assigned",
                "Provider " + provider.getProviderId() + " (risk: " + provider.getRiskLevel()
                        + ") was assigned to you by " + manager.getUsername() + ".");

        return CaseSummaryDto.from(investigationCase);
    }

    @Transactional
    public CaseDetailDto startCase(Long caseId) {
        InvestigationCase investigationCase = requireCase(caseId);
        User current = requireOwnerOrAdmin(investigationCase, currentUser());

        String status = investigationCase.getStatus();
        if (!InvestigationCase.Status.ASSIGNED.name().equals(status)
                && !InvestigationCase.Status.REJECTED.name().equals(status)) {
            throw new BadRequestException("Only assigned or rejected cases can be started.");
        }

        investigationCase.setStatus(InvestigationCase.Status.IN_PROGRESS.name());
        investigationCase = caseRepository.save(investigationCase);

        recordActivity(current, UserActivity.Type.CASE_STARTED,
                "Started investigation of provider " + investigationCase.getProviderId() + ".");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.INVESTIGATION_STARTED,
                "Investigation started",
                "Investigation started by " + current.getUsername() + ".", current);

        notifyCaseManager(investigationCase, Notification.Type.INVESTIGATION_STARTED,
                "Investigation started",
                "Investigation of provider " + investigationCase.getProviderId()
                        + " was started by " + current.getUsername() + ".");

        return toDetail(investigationCase);
    }

    @Transactional
    public CaseDetailDto addNote(Long caseId, NoteRequest request) {
        InvestigationCase investigationCase = requireCase(caseId);
        User current = requireOwnerOrAdmin(investigationCase, currentUser());

        if (InvestigationCase.Status.APPROVED.name().equals(investigationCase.getStatus())) {
            throw new BadRequestException("Notes cannot be added to an approved case.");
        }

        InvestigationNote note = new InvestigationNote();
        note.setInvestigationCase(investigationCase);
        note.setAuthorId(current.getId());
        note.setAuthorName(current.getUsername());
        note.setContent(request.content());
        noteRepository.save(note);

        recordActivity(current, UserActivity.Type.NOTE_ADDED,
                "Added a note to case for provider " + investigationCase.getProviderId() + ".");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.NOTE_ADDED,
                "Note added",
                "Investigation note added by " + current.getUsername() + ".", current);

        return toDetail(investigationCase);
    }

    @Transactional
    public CaseDetailDto submitReport(Long caseId, ReportRequest request) {
        InvestigationCase investigationCase = requireCase(caseId);
        User current = requireOwnerOrAdmin(investigationCase, currentUser());

        String status = investigationCase.getStatus();
        if (InvestigationCase.Status.APPROVED.name().equals(status)) {
            throw new BadRequestException("This case is already approved and cannot be resubmitted.");
        }
        if (InvestigationCase.Status.SUBMITTED.name().equals(status)) {
            throw new BadRequestException("A report has already been submitted and is awaiting review.");
        }

        InvestigationReport report = reportRepository.findByInvestigationCase(investigationCase)
                .orElseGet(InvestigationReport::new);
        report.setInvestigationCase(investigationCase);
        report.setSubmittedById(current.getId());
        report.setSubmittedByName(current.getUsername());
        report.setSummary(request.summary());
        report.setFindings(request.findings());
        report.setRecommendation(request.recommendation());
        report.setDecision(InvestigationReport.Decision.PENDING.name());
        report.setReviewComment(null);
        report.setReviewedById(null);
        report.setReviewedByName(null);
        report.setSubmittedAt(java.time.Instant.now());
        report.setReviewedAt(null);
        reportRepository.save(report);

        investigationCase.setStatus(InvestigationCase.Status.SUBMITTED.name());
        investigationCase.setCompletedAt(null);
        investigationCase = caseRepository.save(investigationCase);

        recordActivity(current, UserActivity.Type.REPORT_SUBMITTED,
                "Submitted the investigation report for provider "
                        + investigationCase.getProviderId() + ".");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.REPORT_SUBMITTED,
                "Report submitted",
                "Investigation report submitted by " + current.getUsername() + ".", current);

        notifyCaseManager(investigationCase, Notification.Type.NEW_REPORT_SUBMITTED,
                "New report submitted",
                "A report for provider " + investigationCase.getProviderId()
                        + " was submitted by " + current.getUsername() + ".");

        return toDetail(investigationCase);
    }

    @Transactional
    public CaseDetailDto approveCase(Long caseId, ReviewRequest request) {
        User reviewer = requireManagerOrAdmin(currentUser());
        InvestigationCase investigationCase = requireCase(caseId);
        InvestigationReport report = requirePendingReport(investigationCase);

        report.setDecision(InvestigationReport.Decision.APPROVED.name());
        report.setReviewComment(request.comment());
        report.setReviewedById(reviewer.getId());
        report.setReviewedByName(reviewer.getUsername());
        report.setReviewedAt(java.time.Instant.now());
        reportRepository.save(report);

        investigationCase.setStatus(InvestigationCase.Status.APPROVED.name());
        investigationCase = caseRepository.save(investigationCase);

        recordActivity(reviewer, UserActivity.Type.REPORT_APPROVED,
                "Approved the report for provider " + investigationCase.getProviderId() + ".");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.REPORT_APPROVED,
                "Report approved",
                "Report approved by " + reviewer.getUsername() + ".", reviewer);

        notificationService.notify(investigationCase.getAssignedToId(), Notification.Type.REPORT_APPROVED,
                "Report approved",
                "Your report for provider " + investigationCase.getProviderId()
                        + " was approved by " + reviewer.getUsername() + ".");

        return toDetail(investigationCase);
    }

    @Transactional
    public CaseDetailDto rejectCase(Long caseId, ReviewRequest request) {
        User reviewer = requireManagerOrAdmin(currentUser());
        InvestigationCase investigationCase = requireCase(caseId);
        InvestigationReport report = requirePendingReport(investigationCase);

        if (!StringUtils.hasText(request.comment())) {
            throw new BadRequestException("A review comment is required when rejecting a report.");
        }

        report.setDecision(InvestigationReport.Decision.REJECTED.name());
        report.setReviewComment(request.comment());
        report.setReviewedById(reviewer.getId());
        report.setReviewedByName(reviewer.getUsername());
        report.setReviewedAt(java.time.Instant.now());
        reportRepository.save(report);

        investigationCase.setStatus(InvestigationCase.Status.REJECTED.name());
        investigationCase = caseRepository.save(investigationCase);

        recordActivity(reviewer, UserActivity.Type.REPORT_REJECTED,
                "Rejected the report for provider " + investigationCase.getProviderId() + " (case "
                        + investigationCase.getId() + ").");

        recordTimeline(investigationCase, CaseTimelineEvent.Type.REPORT_REJECTED,
                "Report rejected",
                "Report rejected by " + reviewer.getUsername() + ".", reviewer);

        notificationService.notify(investigationCase.getAssignedToId(), Notification.Type.REPORT_REJECTED,
                "Report rejected",
                "Your report for provider " + investigationCase.getProviderId()
                        + " was rejected by " + reviewer.getUsername() + ".");

        return toDetail(investigationCase);
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private CaseDetailDto toDetail(InvestigationCase investigationCase) {
        InvestigationReport report = reportRepository.findByInvestigationCase(investigationCase).orElse(null);
        List<CaseNoteDto> notes = noteRepository
                .findByInvestigationCaseOrderByCreatedAtAsc(investigationCase).stream()
                .map(n -> new CaseNoteDto(n.getId(), n.getAuthorName(), n.getContent(), n.getCreatedAt()))
                .toList();
        return CaseDetailDto.from(investigationCase, report, notes, loadShapFactors(investigationCase));
    }

    private List<FlaskShapFactor> loadShapFactors(InvestigationCase investigationCase) {
        AnalysisRun run = analysisRunRepository.findByAnalysisId(investigationCase.getAnalysisId())
                .orElse(null);
        if (run == null) {
            return List.of();
        }
        return shapFactorRepository
                .findByAnalysisRunAndProviderIdOrderByShapValueDesc(run, investigationCase.getProviderId())
                .stream()
                .map(f -> new FlaskShapFactor(f.getFeatureName(), f.getFeatureValue(),
                        f.getShapValue(), f.getImpact()))
                .toList();
    }

    private void notifyCaseManager(InvestigationCase investigationCase,
                                   Notification.Type type, String title, String message) {
        if (investigationCase.getAssignedById() != null) {
            userRepository.findById(investigationCase.getAssignedById())
                    .filter(u -> u.getRole() == User.Role.MANAGER && u.isEnabled())
                    .ifPresentOrElse(
                            manager -> notificationService.notify(manager.getId(), type, title, message),
                            () -> notificationService.notifyManagers(type, title, message));
        } else {
            notificationService.notifyManagers(type, title, message);
        }
    }

    private void recordTimeline(InvestigationCase investigationCase, CaseTimelineEvent.Type type,
                                String title, String description, User actor) {
        CaseTimelineEvent event = new CaseTimelineEvent();
        event.setInvestigationCase(investigationCase);
        event.setEventType(type.name());
        event.setTitle(truncate(title, 200));
        event.setDescription(truncate(description, 500));
        if (actor != null) {
            event.setActorId(actor.getId());
            event.setActorName(actor.getUsername());
        }
        timelineRepository.save(event);
    }

    private InvestigationCase requireCase(Long caseId) {
        return caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigation case not found: " + caseId));
    }

    private InvestigationReport requirePendingReport(InvestigationCase investigationCase) {
        if (!InvestigationCase.Status.SUBMITTED.name().equals(investigationCase.getStatus())) {
            throw new BadRequestException(
                    "Only a submitted report awaiting review can be approved or rejected.");
        }
        return reportRepository.findByInvestigationCase(investigationCase)
                .orElseThrow(() -> new BadRequestException("No report has been submitted for this case."));
    }

    private AnalysisRun resolveCompletedAnalysis(String analysisId) {
        if (StringUtils.hasText(analysisId)) {
            return analysisRunRepository.findByAnalysisId(analysisId)
                    .filter(run -> AnalysisRun.Status.COMPLETED.name().equals(run.getStatus()))
                    .orElse(null);
        }
        return analysisRunRepository
                .findFirstByStatusOrderByCreatedAtDesc(AnalysisRun.Status.COMPLETED.name())
                .orElse(null);
    }

    private void recordActivity(User user, UserActivity.Type type, String description) {
        UserActivity activity = new UserActivity();
        activity.setUserId(user.getId());
        activity.setUsername(user.getUsername());
        activity.setActivityType(type.name());
        activity.setDescription(truncate(description, 500));
        activityRepository.save(activity);
    }

    private User requireManagerOrAdmin(User user) {
        if (user == null || (user.getRole() != User.Role.MANAGER && user.getRole() != User.Role.ADMIN)) {
            throw new AccessDeniedException("Only managers and admins can perform this action.");
        }
        return user;
    }

    private User requireOwnerOrAdmin(InvestigationCase investigationCase, User user) {
        if (user == null || (user.getRole() != User.Role.ADMIN
                && !investigationCase.getAssignedToId().equals(user.getId()))) {
            throw new AccessDeniedException("Only the assigned investigator or an admin can perform this action.");
        }
        return user;
    }

    private void requireManagerAdminOrOwner(InvestigationCase investigationCase, User user) {
        if (user == null || (user.getRole() != User.Role.MANAGER && user.getRole() != User.Role.ADMIN
                && !investigationCase.getAssignedToId().equals(user.getId()))) {
            throw new AccessDeniedException("You do not have access to this case.");
        }
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        return userRepository.findByUsername(authentication.getName()).orElse(null);
    }

    private String key(String type, Instant at) {
        long second = at.toEpochMilli() / 1000;
        return type + "|" + second;
    }

    private static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}
