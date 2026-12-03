package com.fraud.detection.service;

import com.fraud.detection.dto.provider.ProviderDetailDto;
import com.fraud.detection.dto.provider.ProviderPageResponse;
import com.fraud.detection.dto.provider.ProviderResultDto;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.ProviderRiskResult;
import com.fraud.detection.entity.ShapFactor;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.AnalysisRunRepository;
import com.fraud.detection.repository.ProviderRiskResultRepository;
import com.fraud.detection.repository.ShapFactorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class ProviderService {

    private final AnalysisRunRepository analysisRunRepository;
    private final ProviderRiskResultRepository providerRiskResultRepository;
    private final ShapFactorRepository shapFactorRepository;
    private final AnalysisService analysisService;

    public ProviderService(AnalysisRunRepository analysisRunRepository,
                           ProviderRiskResultRepository providerRiskResultRepository,
                           ShapFactorRepository shapFactorRepository,
                           AnalysisService analysisService) {
        this.analysisRunRepository = analysisRunRepository;
        this.providerRiskResultRepository = providerRiskResultRepository;
        this.shapFactorRepository = shapFactorRepository;
        this.analysisService = analysisService;
    }

    @Transactional(readOnly = true)
    public ProviderPageResponse listProviders(String analysisId, String search, String riskLevel,
                                              String sortBy, String order, int page, int size) {
        AnalysisRun run = resolveAnalysis(analysisId);
        if (run == null) {
            return new ProviderPageResponse(List.of(), 0, 0, page, size);
        }

        Sort sort = buildSort(sortBy, order);
        Pageable pageable = PageRequest.of(page, size, sort);
        String searchTerm = StringUtils.hasText(search) ? search.trim() : "";

        Page<ProviderRiskResult> pageResult;
        boolean hasSearch = StringUtils.hasText(searchTerm);
        boolean hasRisk = StringUtils.hasText(riskLevel);

        if (hasSearch && hasRisk) {
            pageResult = providerRiskResultRepository
                    .findByAnalysisRunAndProviderIdContainingAndRiskLevel(
                            run, searchTerm, riskLevel.toUpperCase(), pageable);
        } else if (hasSearch) {
            pageResult = providerRiskResultRepository
                    .findByAnalysisRunAndProviderIdContaining(run, searchTerm, pageable);
        } else if (hasRisk) {
            pageResult = providerRiskResultRepository
                    .findByAnalysisRunAndRiskLevel(run, riskLevel.toUpperCase(), pageable);
        } else {
            pageResult = providerRiskResultRepository.findByAnalysisRun(run, pageable);
        }

        List<ProviderResultDto> content = pageResult.getContent().stream()
                .map(ProviderResultDto::from).toList();

        return new ProviderPageResponse(
                content,
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                page,
                size
        );
    }

    @Transactional(readOnly = true)
    public ProviderDetailDto getProvider(String providerId, String analysisId) {
        AnalysisRun run = resolveAnalysis(analysisId);
        if (run == null) {
            throw new ResourceNotFoundException(
                    "No completed analysis available. Run an analysis first.");
        }

        ProviderRiskResult result = providerRiskResultRepository
                .findByAnalysisRunAndProviderId(run, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Provider not found in the current analysis: " + providerId));

        List<ShapFactor> shap = shapFactorRepository
                .findByAnalysisRunAndProviderIdOrderByShapValueDesc(run, providerId);

        List<com.fraud.detection.dto.flask.FlaskShapFactor> shapFactors = shap.stream()
                .map(f -> new com.fraud.detection.dto.flask.FlaskShapFactor(
                        f.getFeatureName(), f.getFeatureValue(), f.getShapValue(), f.getImpact()))
                .toList();

        return new ProviderDetailDto(
                result.getProviderId(),
                result.getFraudProbability(),
                result.getRiskScore(),
                result.getPrediction(),
                result.getRiskLevel(),
                run.getAnalysisId(),
                run.getMode(),
                shapFactors
        );
    }

    @Transactional(readOnly = true)
    public List<ProviderRiskResult> allResultsForCompletedRun(String analysisId) {
        AnalysisRun run = analysisService.requireCompletedAnalysis(analysisId);
        return providerRiskResultRepository.findByAnalysisRunOrderByRiskScoreDesc(run);
    }

    private AnalysisRun resolveAnalysis(String analysisId) {
        if (StringUtils.hasText(analysisId)) {
            return analysisRunRepository.findByAnalysisId(analysisId)
                    .filter(run -> AnalysisRun.Status.COMPLETED.name().equals(run.getStatus()))
                    .orElse(null);
        }
        return analysisRunRepository
                .findFirstByStatusOrderByCreatedAtDesc(AnalysisRun.Status.COMPLETED.name())
                .orElse(null);
    }

    private Sort buildSort(String sortBy, String order) {
        String field = switch (sortBy == null ? "riskScore" : sortBy) {
            case "providerId" -> "providerId";
            case "fraudProbability" -> "fraudProbability";
            default -> "riskScore";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(order)
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }
}
