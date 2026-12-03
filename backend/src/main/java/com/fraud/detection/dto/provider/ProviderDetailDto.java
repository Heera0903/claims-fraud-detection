package com.fraud.detection.dto.provider;

import com.fraud.detection.dto.flask.FlaskShapFactor;

import java.util.List;

public record ProviderDetailDto(
        String providerId,
        Double fraudProbability,
        Double riskScore,
        String prediction,
        String riskLevel,
        String analysisId,
        String mode,
        List<FlaskShapFactor> shapFactors
) {
}
