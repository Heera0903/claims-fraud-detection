package com.fraud.detection.dto.report;

import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;

import java.util.List;
import java.util.Map;

/**
 * Report payload assembled by Spring Boot from stored analysis results.
 * Report generation business logic lives on the backend.
 */
public record ReportDto(
        AnalysisSummaryDto analysis,
        Map<String, Integer> predictionSummary,
        Map<String, Integer> riskSummary,
        ProviderResultDto topRiskProvider,
        List<FlaskShapFactor> topRiskExplanation,
        List<ProviderResultDto> highRiskProviders,
        Long totalReimbursement,
        Long totalClaims,
        Double averageReimbursementPerClaim,
        Integer geographicStatesFound,
        Integer geographicCountiesFound,
        List<StateRowDto> geographicDistribution,
        String generatedAt
) {
}
