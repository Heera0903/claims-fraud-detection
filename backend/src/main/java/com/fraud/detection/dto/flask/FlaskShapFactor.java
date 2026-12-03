package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Mirrors a single SHAP factor returned by the Flask ML service.
 */
public record FlaskShapFactor(
        @JsonProperty("Feature") String feature,
        @JsonProperty("Feature_Value") Double featureValue,
        @JsonProperty("SHAP_Value") Double shapValue,
        @JsonProperty("Impact") String impact
) {
}
