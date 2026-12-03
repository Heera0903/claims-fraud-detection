package com.fraud.detection.dto.geographic;

import java.time.Instant;
import java.util.List;

public record GeographicResponseDto(
        String analysisId,
        String mode,
        Instant createdAt,
        String latestRunMode,
        GeographicMetadataDto metadata,
        List<StateRowDto> states,
        List<CountyRowDto> counties
) {
}
