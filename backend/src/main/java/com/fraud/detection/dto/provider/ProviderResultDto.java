package com.fraud.detection.dto.provider;

import com.fraud.detection.entity.ProviderRiskResult;

public record ProviderResultDto(
        String providerId,
        Double fraudProbability,
        Double riskScore,
        String prediction,
        String riskLevel
) {

    public static ProviderResultDto from(ProviderRiskResult result) {
        return new ProviderResultDto(
                result.getProviderId(),
                result.getFraudProbability(),
                result.getRiskScore(),
                result.getPrediction(),
                result.getRiskLevel()
        );
    }
}
