package com.fraud.detection.dto.cases;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "Content is required")
        @Size(max = 4000, message = "Note content must be at most 4000 characters")
        String content
) {
}
