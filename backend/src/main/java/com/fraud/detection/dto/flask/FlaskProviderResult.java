package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Mirrors a single provider result row returned by the Flask ML service.
 */
public record FlaskProviderResult(
        @JsonProperty("Provider") String provider,
        @JsonProperty("Fraud_Probability") Double fraudProbability,
        @JsonProperty("Risk_Score") Double riskScore,
        @JsonProperty("Prediction") String prediction,
        @JsonProperty("Risk_Level") String riskLevel
) {
}
