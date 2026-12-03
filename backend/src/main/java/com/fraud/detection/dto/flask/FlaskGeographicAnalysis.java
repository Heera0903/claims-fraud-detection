package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record FlaskGeographicAnalysis(
        @JsonProperty("by_state") List<FlaskStateRow> byState,
        @JsonProperty("by_county") List<FlaskCountyRow> byCounty,
        @JsonProperty("metadata") FlaskGeographicMetadata metadata
) {
}
