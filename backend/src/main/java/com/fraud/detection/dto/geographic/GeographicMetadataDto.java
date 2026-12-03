package com.fraud.detection.dto.geographic;

public record GeographicMetadataDto(
        Long totalClaims,
        Long claimsWithGeography,
        Long claimsWithoutGeography,
        Double geographicCoveragePercentage,
        Integer statesFound,
        Integer countiesFound
) {
}
