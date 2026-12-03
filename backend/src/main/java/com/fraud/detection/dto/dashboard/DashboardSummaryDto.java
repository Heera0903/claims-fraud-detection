package com.fraud.detection.dto.dashboard;

import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;

import java.util.List;
import java.util.Map;

/**
 * Data shown on the main dashboard. All values are derived from the most
 * recent COMPLETED analysis run, never fabricated.
 */
public record DashboardSummaryDto(
        boolean hasAnalysis,
        String analysisId,
        long totalProviders,
        long highRisk,
        long mediumRisk,
        long lowRisk,
        long fraudPredictions,
        long notFraudPredictions,
        Map<String, Integer> riskSummary,
        Map<String, Integer> predictionSummary,
        List<ProviderResultDto> topProviders,
        ClaimsSummaryDto claimsSummary,
        ReimbursementSummaryDto reimbursementSummary,
        ProviderResultDto topRiskProvider,
        List<FlaskShapFactor> explainableAiSummary,
        List<StateRowDto> geographicDistribution
) {

    public record ClaimsSummaryDto(
            Long totalClaims,
            Long claimsWithGeography,
            Long claimsWithoutGeography,
            Double geographicCoveragePercentage,
            Integer statesFound,
            Integer countiesFound
    ) {
    }

    public record ReimbursementSummaryDto(
            Double totalReimbursement,
            Double averageReimbursementPerClaim
    ) {
    }
}
