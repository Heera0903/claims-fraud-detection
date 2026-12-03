package com.fraud.detection.dto.cases;

import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.entity.InvestigationCase;
import com.fraud.detection.entity.InvestigationReport;

import java.time.Instant;
import java.util.List;

public record CaseDetailDto(
        Long id,
        String analysisId,
        String providerId,
        Double fraudProbability,
        Double riskScore,
        String prediction,
        String riskLevel,
        String assignedByName,
        Long assignedById,
        String assignedToName,
        Long assignedToId,
        String status,
        Instant assignedAt,
        Instant updatedAt,
        Instant completedAt,
        CaseReportDto report,
        List<CaseNoteDto> notes,
        List<FlaskShapFactor> shapFactors
) {

    public static CaseDetailDto from(InvestigationCase c, InvestigationReport report,
                                     List<CaseNoteDto> notes, List<FlaskShapFactor> shapFactors) {
        CaseReportDto reportDto = report == null ? null : new CaseReportDto(
                report.getId(),
                report.getSubmittedByName(),
                report.getSummary(),
                report.getFindings(),
                report.getRecommendation(),
                report.getDecision(),
                report.getReviewComment(),
                report.getReviewedByName(),
                report.getSubmittedAt(),
                report.getReviewedAt()
        );
        return new CaseDetailDto(
                c.getId(),
                c.getAnalysisId(),
                c.getProviderId(),
                c.getFraudProbability(),
                c.getRiskScore(),
                c.getPrediction(),
                c.getRiskLevel(),
                c.getAssignedByName(),
                c.getAssignedById(),
                c.getAssignedToName(),
                c.getAssignedToId(),
                c.getStatus(),
                c.getAssignedAt(),
                c.getUpdatedAt(),
                c.getCompletedAt(),
                reportDto,
                notes,
                shapFactors == null ? List.of() : shapFactors
        );
    }
}
