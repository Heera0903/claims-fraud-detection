package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Response of Flask POST /predict-csv (Mode 2 - Quick Analysis).
 */
public record FlaskQuickAnalysisResponse(
        @JsonProperty("status") String status,
        @JsonProperty("mode") String mode,
        @JsonProperty("rows_processed") Integer rowsProcessed,
        @JsonProperty("feature_count") Integer featureCount,
        @JsonProperty("threshold") Double threshold,
        @JsonProperty("prediction_summary") java.util.Map<String, Integer> predictionSummary,
        @JsonProperty("risk_summary") java.util.Map<String, Integer> riskSummary,
        @JsonProperty("top_risk_result") FlaskProviderResult topRiskResult,
        @JsonProperty("top_risk_explanation") List<FlaskShapFactor> topRiskExplanation,
        @JsonProperty("explanations") Map<String, List<FlaskShapFactor>> explanations,
        @JsonProperty("results") List<FlaskProviderResult> results
) {
}
