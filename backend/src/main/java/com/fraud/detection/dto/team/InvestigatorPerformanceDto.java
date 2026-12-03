package com.fraud.detection.dto.team;

import java.time.Instant;

public record InvestigatorPerformanceDto(
        Long userId,
        String username,
        String email,
        long assignedFiles,
        long pendingFiles,
        long completedFiles,
        Instant lastLogin,
        int loginCount
) {
}
