package com.fraud.detection.dto.provider;

import java.util.List;

public record ProviderPageResponse(
        List<ProviderResultDto> content,
        long totalElements,
        int totalPages,
        int page,
        int size
) {
}
