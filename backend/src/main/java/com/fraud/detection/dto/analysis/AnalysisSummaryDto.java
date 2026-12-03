package com.fraud.detection.dto.analysis;

import com.fraud.detection.entity.AnalysisRun;

import java.time.Instant;
import java.util.Map;

public record AnalysisSummaryDto(
        Long id,
        String analysisId,
        String mode,
        String status,
        String initiatedBy,
        Integer rowsProcessed,
        Integer featureCount,
        Double threshold,
        Integer fraudCount,
        Integer notFraudCount,
        Integer highRiskCount,
        Integer mediumRiskCount,
        Integer lowRiskCount,
        String topRiskProviderId,
        Instant createdAt,
        Instant completedAt,
        String errorMessage
) {

    public static AnalysisSummaryDto from(AnalysisRun run) {
        return new AnalysisSummaryDto(
                run.getId(),
                run.getAnalysisId(),
                run.getMode(),
                run.getStatus(),
                run.getInitiatedBy(),
                run.getRowsProcessed(),
                run.getFeatureCount(),
                run.getThreshold(),
                run.getFraudCount(),
                run.getNotFraudCount(),
                run.getHighRiskCount(),
                run.getMediumRiskCount(),
                run.getLowRiskCount(),
                run.getTopRiskProviderId(),
                run.getCreatedAt(),
                run.getCompletedAt(),
                run.getErrorMessage()
        );
    }

    public static Map<String, Integer> riskSummary(AnalysisRun run) {
        return Map.of(
                "HIGH", run.getHighRiskCount() != null ? run.getHighRiskCount() : 0,
                "MEDIUM", run.getMediumRiskCount() != null ? run.getMediumRiskCount() : 0,
                "LOW", run.getLowRiskCount() != null ? run.getLowRiskCount() : 0
        );
    }

    public static Map<String, Integer> predictionSummary(AnalysisRun run) {
        return Map.of(
                "Fraud", run.getFraudCount() != null ? run.getFraudCount() : 0,
                "Not Fraud", run.getNotFraudCount() != null ? run.getNotFraudCount() : 0
        );
    }
}
