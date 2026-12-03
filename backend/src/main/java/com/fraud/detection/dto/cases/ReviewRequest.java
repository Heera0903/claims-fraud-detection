package com.fraud.detection.dto.cases;

import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @Size(max = 20000, message = "Review comment must be at most 20000 characters")
        String comment
) {
}
