package com.fraud.detection.dto.cases;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CaseAssignmentRequest(
        @NotBlank(message = "analysisId is required")
        String analysisId,

        @NotBlank(message = "providerId is required")
        String providerId,

        @NotNull(message = "assignedToId is required")
        Long assignedToId
) {
}
