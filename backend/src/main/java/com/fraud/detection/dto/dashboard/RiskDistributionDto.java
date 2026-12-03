package com.fraud.detection.dto.dashboard;

public record RiskDistributionDto(
        long high,
        long medium,
        long low
) {
}
