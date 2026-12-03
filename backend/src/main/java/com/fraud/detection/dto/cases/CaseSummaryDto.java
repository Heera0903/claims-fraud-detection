package com.fraud.detection.dto.cases;

import com.fraud.detection.entity.InvestigationCase;

import java.time.Instant;

public record CaseSummaryDto(
        Long id,
        String analysisId,
        String providerId,
        Double riskScore,
        String riskLevel,
        String prediction,
        String assignedByName,
        Long assignedToId,
        String assignedToName,
        String status,
        Instant assignedAt,
        Instant updatedAt
) {

    public static CaseSummaryDto from(InvestigationCase c) {
        return new CaseSummaryDto(
                c.getId(),
                c.getAnalysisId(),
                c.getProviderId(),
                c.getRiskScore(),
                c.getRiskLevel(),
                c.getPrediction(),
                c.getAssignedByName(),
                c.getAssignedToId(),
                c.getAssignedToName(),
                c.getStatus(),
                c.getAssignedAt(),
                c.getUpdatedAt()
        );
    }
}
