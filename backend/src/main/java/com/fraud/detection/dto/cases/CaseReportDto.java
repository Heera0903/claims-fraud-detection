package com.fraud.detection.dto.cases;

import java.time.Instant;

public record CaseReportDto(
        Long id,
        String submittedByName,
        String summary,
        String findings,
        String recommendation,
        String decision,
        String reviewComment,
        String reviewedByName,
        Instant submittedAt,
        Instant reviewedAt
) {
}
