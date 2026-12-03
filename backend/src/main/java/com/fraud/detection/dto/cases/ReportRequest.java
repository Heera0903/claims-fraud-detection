package com.fraud.detection.dto.cases;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotBlank(message = "Summary is required")
        @Size(max = 20000, message = "Summary must be at most 20000 characters")
        String summary,

        @Size(max = 20000, message = "Findings must be at most 20000 characters")
        String findings,

        @Size(max = 20000, message = "Recommendation must be at most 20000 characters")
        String recommendation
) {
}
