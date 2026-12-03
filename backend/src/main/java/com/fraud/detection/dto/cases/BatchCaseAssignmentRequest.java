package com.fraud.detection.dto.cases;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BatchCaseAssignmentRequest(
        @NotBlank(message = "analysisId is required")
        String analysisId,

        @NotEmpty(message = "At least one providerId is required")
        List<String> providerIds,

        @NotNull(message = "assignedToId is required")
        Long assignedToId
) {
}
