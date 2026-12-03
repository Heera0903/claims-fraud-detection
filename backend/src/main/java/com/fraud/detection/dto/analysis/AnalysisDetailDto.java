package com.fraud.detection.dto.analysis;

import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.CountyRowDto;
import com.fraud.detection.dto.geographic.GeographicMetadataDto;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;

import java.util.List;
import java.util.Map;

public record AnalysisDetailDto(
        AnalysisSummaryDto summary,
        Map<String, Integer> predictionSummary,
        Map<String, Integer> riskSummary,
        ProviderResultDto topRiskProvider,
        List<FlaskShapFactor> topRiskExplanation,
        List<ProviderResultDto> results,
        GeographicMetadataDto geographicMetadata,
        List<StateRowDto> geographicStates,
        List<CountyRowDto> geographicCounties
) {
}
