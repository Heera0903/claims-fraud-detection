package com.fraud.detection.dto.cases;

import java.util.List;

public record BatchCaseAssignmentResult(
        List<CaseSummaryDto> created,
        List<String> skipped
) {
}
