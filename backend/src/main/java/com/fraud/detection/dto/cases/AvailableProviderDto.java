package com.fraud.detection.dto.cases;

import com.fraud.detection.entity.ProviderRiskResult;

import java.time.Instant;

public record AvailableProviderDto(
        String analysisId,
        String providerId,
        Double fraudProbability,
        Double riskScore,
        String prediction,
        String riskLevel,
        Instant analysisCreatedAt
) {

    public static AvailableProviderDto from(String analysisId, ProviderRiskResult result,
                                            Instant analysisCreatedAt) {
        return new AvailableProviderDto(
                analysisId,
                result.getProviderId(),
                result.getFraudProbability(),
                result.getRiskScore(),
                result.getPrediction(),
                result.getRiskLevel(),
                analysisCreatedAt
        );
    }
}
