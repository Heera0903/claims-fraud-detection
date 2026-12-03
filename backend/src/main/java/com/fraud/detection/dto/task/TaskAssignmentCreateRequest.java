package com.fraud.detection.dto.task;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TaskAssignmentCreateRequest(
        @NotNull(message = "Investigator is required")
        Long investigatorId,

        @NotNull(message = "At least one provider is required")
        @NotEmpty(message = "At least one provider is required")
        List<String> providerIds
) {
}
