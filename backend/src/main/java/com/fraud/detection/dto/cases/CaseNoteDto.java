package com.fraud.detection.dto.cases;

import java.time.Instant;

public record CaseNoteDto(
        Long id,
        String authorName,
        String content,
        Instant createdAt
) {
}
