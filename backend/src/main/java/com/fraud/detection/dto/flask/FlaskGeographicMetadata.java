package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FlaskGeographicMetadata(
        @JsonProperty("total_claims") Long totalClaims,
        @JsonProperty("claims_with_geography") Long claimsWithGeography,
        @JsonProperty("claims_without_geography") Long claimsWithoutGeography,
        @JsonProperty("geographic_coverage_percentage") Double geographicCoveragePercentage,
        @JsonProperty("states_found") Integer statesFound,
        @JsonProperty("counties_found") Integer countiesFound
) {
}
