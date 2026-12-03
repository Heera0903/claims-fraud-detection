package com.fraud.detection.service;

import com.fraud.detection.dto.dashboard.DashboardSummaryDto;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.GeographicMetadataDto;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicStateRow;
import com.fraud.detection.entity.ProviderRiskResult;
import com.fraud.detection.entity.ShapFactor;
import com.fraud.detection.repository.AnalysisRunRepository;
import com.fraud.detection.repository.GeographicStateRepository;
import com.fraud.detection.repository.ProviderRiskResultRepository;
import com.fraud.detection.repository.ShapFactorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds dashboard figures exclusively from the most recent COMPLETED
 * analysis run. No values are hardcoded or fabricated.
 */
@Service
public class DashboardService {

    private final AnalysisRunRepository analysisRunRepository;
    private final ProviderRiskResultRepository providerRiskResultRepository;
    private final ShapFactorRepository shapFactorRepository;
    private final GeographicStateRepository geographicStateRepository;
    private final AnalysisService analysisService;

    public DashboardService(AnalysisRunRepository analysisRunRepository,
                            ProviderRiskResultRepository providerRiskResultRepository,
                            ShapFactorRepository shapFactorRepository,
                            GeographicStateRepository geographicStateRepository,
                            AnalysisService analysisService) {
        this.analysisRunRepository = analysisRunRepository;
        this.providerRiskResultRepository = providerRiskResultRepository;
        this.shapFactorRepository = shapFactorRepository;
        this.geographicStateRepository = geographicStateRepository;
        this.analysisService = analysisService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto summary() {
        AnalysisRun latest = analysisRunRepository
                .findFirstByStatusOrderByCreatedAtDesc(AnalysisRun.Status.COMPLETED.name())
                .orElse(null);

        if (latest == null) {
            return empty();
        }

        List<ProviderRiskResult> all = providerRiskResultRepository
                .findByAnalysisRunOrderByRiskScoreDesc(latest);

        List<ProviderResultDto> topProviders = all.stream()
                .limit(10).map(ProviderResultDto::from).toList();

        ProviderResultDto topRiskProvider = null;
        if (latest.getTopRiskProviderId() != null) {
            topRiskProvider = providerRiskResultRepository
                    .findByAnalysisRunAndProviderId(latest, latest.getTopRiskProviderId())
                    .map(ProviderResultDto::from).orElse(null);
        }

        List<FlaskShapFactor> xai = latest.getTopRiskProviderId() == null ? List.of()
                : shapFactorRepository
                        .findByAnalysisRunAndProviderIdOrderByShapValueDesc(latest, latest.getTopRiskProviderId())
                        .stream()
                        .map(f -> new FlaskShapFactor(f.getFeatureName(), f.getFeatureValue(),
                                f.getShapValue(), f.getImpact()))
                        .toList();

        GeographicMetadataDto geoMeta = analysisService.parseMetadata(latest);

        List<GeographicStateRow> stateRows = geographicStateRepository
                .findByAnalysisRunOrderByClaimCountDesc(latest);

        boolean hasGeography = !stateRows.isEmpty();
        Double totalReimbursement = hasGeography
                ? stateRows.stream()
                        .map(GeographicStateRow::getTotalReimbursement)
                        .filter(java.util.Objects::nonNull)
                        .reduce(0.0, Double::sum)
                : null;

        Long totalClaims = geoMeta != null ? geoMeta.totalClaims() : null;
        Double avgReimbursement = (hasGeography && totalClaims != null && totalClaims > 0)
                ? totalReimbursement / totalClaims
                : null;

        List<StateRowDto> geographicDistribution = stateRows.stream()
                .limit(12).map(StateRowDto::from).toList();

        return new DashboardSummaryDto(
                true,
                latest.getAnalysisId(),
                all.size(),
                nullSafe(latest.getHighRiskCount()),
                nullSafe(latest.getMediumRiskCount()),
                nullSafe(latest.getLowRiskCount()),
                nullSafe(latest.getFraudCount()),
                nullSafe(latest.getNotFraudCount()),
                riskSummaryMap(latest),
                predictionSummaryMap(latest),
                topProviders,
                geoMeta == null ? null
                        : new DashboardSummaryDto.ClaimsSummaryDto(
                                geoMeta.totalClaims(),
                                geoMeta.claimsWithGeography(),
                                geoMeta.claimsWithoutGeography(),
                                geoMeta.geographicCoveragePercentage(),
                                geoMeta.statesFound(),
                                geoMeta.countiesFound()),
                hasGeography
                        ? new DashboardSummaryDto.ReimbursementSummaryDto(totalReimbursement, avgReimbursement)
                        : null,
                topRiskProvider,
                xai,
                geographicDistribution
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Integer> riskDistribution() {
        AnalysisRun latest = analysisRunRepository
                .findFirstByStatusOrderByCreatedAtDesc(AnalysisRun.Status.COMPLETED.name())
                .orElse(null);
        if (latest == null) {
            return Map.of("HIGH", 0, "MEDIUM", 0, "LOW", 0);
        }
        return riskSummaryMap(latest);
    }

    private DashboardSummaryDto empty() {
        return new DashboardSummaryDto(
                false, null, 0, 0, 0, 0, 0, 0,
                Map.of("HIGH", 0, "MEDIUM", 0, "LOW", 0),
                Map.of("Fraud", 0, "Not Fraud", 0),
                List.of(), null, null, null, List.of(), List.of()
        );
    }

    private static Map<String, Integer> riskSummaryMap(AnalysisRun run) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("HIGH", nullSafe(run.getHighRiskCount()));
        map.put("MEDIUM", nullSafe(run.getMediumRiskCount()));
        map.put("LOW", nullSafe(run.getLowRiskCount()));
        return map;
    }

    private static Map<String, Integer> predictionSummaryMap(AnalysisRun run) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("Fraud", nullSafe(run.getFraudCount()));
        map.put("Not Fraud", nullSafe(run.getNotFraudCount()));
        return map;
    }

    private static int nullSafe(Integer value) {
        return value == null ? 0 : value;
    }
}
