package com.fraud.detection.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fraud.detection.client.FlaskMLClient;
import com.fraud.detection.dto.analysis.AnalysisDetailDto;
import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.dto.flask.FlaskFullAnalysisResponse;
import com.fraud.detection.dto.flask.FlaskGeographicMetadata;
import com.fraud.detection.dto.flask.FlaskProviderResult;
import com.fraud.detection.dto.flask.FlaskQuickAnalysisResponse;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.CountyRowDto;
import com.fraud.detection.dto.geographic.GeographicMetadataDto;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicCountyRow;
import com.fraud.detection.entity.GeographicStateRow;
import com.fraud.detection.entity.Notification;
import com.fraud.detection.entity.ProviderRiskResult;
import com.fraud.detection.entity.ShapFactor;
import com.fraud.detection.entity.UserActivity;
import com.fraud.detection.exception.ApiException;
import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.exception.FlaskUnavailableException;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.mapper.AnalysisMapper;
import com.fraud.detection.repository.AnalysisRunRepository;
import com.fraud.detection.repository.GeographicCountyRepository;
import com.fraud.detection.repository.GeographicStateRepository;
import com.fraud.detection.repository.ProviderRiskResultRepository;
import com.fraud.detection.repository.ShapFactorRepository;
import com.fraud.detection.repository.UserActivityRepository;
import com.fraud.detection.util.AnalysisIdGenerator;
import com.fraud.detection.util.DatasetType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private static final long MAX_FILE_SIZE_BYTES = 200L * 1024 * 1024;

    private final FlaskMLClient flaskMLClient;
    private final AnalysisMapper analysisMapper;
    private final DataFileParser dataFileParser;
    private final AnalysisRunRepository analysisRunRepository;
    private final ProviderRiskResultRepository providerRiskResultRepository;
    private final ShapFactorRepository shapFactorRepository;
    private final GeographicStateRepository geographicStateRepository;
    private final GeographicCountyRepository geographicCountyRepository;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final UserActivityRepository activityRepository;

    public AnalysisService(FlaskMLClient flaskMLClient,
                           AnalysisMapper analysisMapper,
                           DataFileParser dataFileParser,
                           AnalysisRunRepository analysisRunRepository,
                           ProviderRiskResultRepository providerRiskResultRepository,
                           ShapFactorRepository shapFactorRepository,
                           GeographicStateRepository geographicStateRepository,
                           GeographicCountyRepository geographicCountyRepository,
                           ObjectMapper objectMapper,
                           NotificationService notificationService,
                           UserActivityRepository activityRepository) {
        this.flaskMLClient = flaskMLClient;
        this.analysisMapper = analysisMapper;
        this.dataFileParser = dataFileParser;
        this.analysisRunRepository = analysisRunRepository;
        this.providerRiskResultRepository = providerRiskResultRepository;
        this.shapFactorRepository = shapFactorRepository;
        this.geographicStateRepository = geographicStateRepository;
        this.geographicCountyRepository = geographicCountyRepository;
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
        this.activityRepository = activityRepository;
    }

    /**
     * Mode 1 - Full Analysis. Accepts four individual CSV/Excel files, one ZIP
     * containing them, or one Excel workbook with four named sheets. Files are
     * normalized to CSV and forwarded to Flask /analyze, then the results are
     * persisted under a new AnalysisRun.
     *
     * Deliberately NOT wrapped in a single transaction: each repository save
     * commits independently so that FAILED runs remain visible in analysis
     * history instead of being rolled back.
     */
    public AnalysisDetailDto runFullAnalysis(MultipartFile provider, MultipartFile beneficiary,
                                             MultipartFile inpatient, MultipartFile outpatient,
                                             MultipartFile zip, MultipartFile workbook,
                                             String username) {
        validateDatasetUpload(provider, beneficiary, inpatient, outpatient, zip, workbook);

        AnalysisRun run = createRun(AnalysisRun.Mode.FULL, username);
        markProcessing(run);

        try {
            Map<DatasetType, byte[]> datasets = dataFileParser.resolveFullAnalysis(
                    provider, beneficiary, inpatient, outpatient, zip, workbook);
            FlaskFullAnalysisResponse response = flaskMLClient.fullAnalysis(
                    datasets.get(DatasetType.PROVIDER),
                    datasets.get(DatasetType.BENEFICIARY),
                    datasets.get(DatasetType.INPATIENT),
                    datasets.get(DatasetType.OUTPATIENT));
            validateFlaskResponse(response.status());
            analysisMapper.applyFullResponse(run, response);
            persist(run, response.results(), response.topRiskExplanation(), response.explanations(),
                    response.geographicAnalysis());
            return finish(run);
        } catch (ApiException ex) {
            markFailed(run, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            log.error("Full analysis failed", ex);
            markFailed(run, ex.getMessage());
            throw new FlaskUnavailableException(
                    "Full analysis failed: " + ex.getMessage());
        }
    }

    /**
     * Mode 2 - Quick Analysis. Forwards the 43-feature file (CSV, Excel or ZIP)
     * to Flask /predict-csv and persists the results under a new AnalysisRun.
     *
     * Deliberately NOT wrapped in a single transaction (see runFullAnalysis).
     */
    public AnalysisDetailDto runQuickAnalysis(MultipartFile file, String username) {
        validateUploadedFile(file, "Feature");

        AnalysisRun run = createRun(AnalysisRun.Mode.QUICK, username);
        markProcessing(run);

        try {
            byte[] csv = dataFileParser.resolveQuickFile(file);
            FlaskQuickAnalysisResponse response = flaskMLClient.quickAnalysis(csv);
            validateFlaskResponse(response.status());
            analysisMapper.applyQuickResponse(run, response);
            persist(run, response.results(), response.topRiskExplanation(), response.explanations(), null);
            return finish(run);
        } catch (ApiException ex) {
            markFailed(run, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            log.error("Quick analysis failed", ex);
            markFailed(run, ex.getMessage());
            throw new FlaskUnavailableException(
                    "Quick analysis failed: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<AnalysisSummaryDto> listAnalyses() {
        return analysisRunRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(AnalysisSummaryDto::from).toList();
    }

    @Transactional(readOnly = true)
    public AnalysisDetailDto getAnalysis(String analysisId) {
        AnalysisRun run = analysisRunRepository.findByAnalysisId(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("Analysis not found: " + analysisId));

        List<ProviderRiskResult> results = providerRiskResultRepository
                .findByAnalysisRunOrderByRiskScoreDesc(run);
        List<ShapFactor> shap = run.getTopRiskProviderId() == null ? List.of()
                : shapFactorRepository
                        .findByAnalysisRunAndProviderIdOrderByShapValueDesc(run, run.getTopRiskProviderId());
        List<GeographicStateRow> states = geographicStateRepository
                .findByAnalysisRunOrderByClaimCountDesc(run);
        List<GeographicCountyRow> counties = geographicCountyRepository
                .findByAnalysisRunOrderByClaimCountDesc(run);

        ProviderResultDto topRisk = null;
        if (run.getTopRiskProviderId() != null) {
            topRisk = providerRiskResultRepository
                    .findByAnalysisRunAndProviderId(run, run.getTopRiskProviderId())
                    .map(ProviderResultDto::from)
                    .orElse(null);
        }

        List<FlaskShapFactor> shapFactors = shap.stream()
                .map(f -> new FlaskShapFactor(f.getFeatureName(), f.getFeatureValue(),
                        f.getShapValue(), f.getImpact()))
                .toList();

        GeographicMetadataDto metadata = parseMetadata(run);
        List<StateRowDto> stateDtos = states.stream().map(StateRowDto::from).toList();
        List<CountyRowDto> countyDtos = counties.stream().map(CountyRowDto::from).toList();

        return new AnalysisDetailDto(
                AnalysisSummaryDto.from(run),
                AnalysisSummaryDto.predictionSummary(run),
                AnalysisSummaryDto.riskSummary(run),
                topRisk,
                shapFactors,
                results.stream().map(ProviderResultDto::from).toList(),
                metadata,
                stateDtos,
                countyDtos
        );
    }

    @Transactional(readOnly = true)
    public AnalysisRun requireCompletedAnalysis(String analysisId) {
        return analysisRunRepository.findByAnalysisId(analysisId)
                .filter(run -> AnalysisRun.Status.COMPLETED.name().equals(run.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Analysis not found or not completed: " + analysisId));
    }

    private void persist(AnalysisRun run,
                         List<FlaskProviderResult> results,
                         List<FlaskShapFactor> topExplanation,
                         Map<String, List<FlaskShapFactor>> explanations,
                         com.fraud.detection.dto.flask.FlaskGeographicAnalysis geographic) {
        List<ProviderRiskResult> providerResults = analysisMapper.toProviderResults(run, results);
        providerRiskResultRepository.saveAll(providerResults);

        List<ShapFactor> shapFactors = analysisMapper.toAllShapFactors(run, explanations);
        if (shapFactors.isEmpty()) {
            String topProviderId = run.getTopRiskProviderId();
            if (topProviderId != null) {
                shapFactors = analysisMapper.toShapFactors(run, topProviderId, topExplanation);
            }
        }
        if (!shapFactors.isEmpty()) {
            shapFactorRepository.saveAll(shapFactors);
        }

        if (geographic != null) {
            geographicStateRepository.saveAll(analysisMapper.toStateRows(run, geographic.byState()));
            geographicCountyRepository.saveAll(analysisMapper.toCountyRows(run, geographic.byCounty()));
        }
    }

    private AnalysisRun createRun(AnalysisRun.Mode mode, String username) {
        AnalysisRun run = new AnalysisRun();
        run.setAnalysisId(AnalysisIdGenerator.next());
        run.setMode(mode.name());
        run.setStatus(AnalysisRun.Status.PENDING.name());
        run.setInitiatedBy(username);
        return analysisRunRepository.save(run);
    }

    private void markProcessing(AnalysisRun run) {
        run.setStatus(AnalysisRun.Status.PROCESSING.name());
        analysisRunRepository.save(run);
    }

    private void markFailed(AnalysisRun run, String error) {
        run.setStatus(AnalysisRun.Status.FAILED.name());
        run.setErrorMessage(truncate(error, 2000));
        analysisRunRepository.save(run);
    }

    private AnalysisDetailDto finish(AnalysisRun run) {
        run.setStatus(AnalysisRun.Status.COMPLETED.name());
        run = analysisRunRepository.save(run);
        onCompleted(run);
        return getAnalysis(run.getAnalysisId());
    }

    /**
     * Additive post-completion hooks: high-risk provider notification for
     * managers and an entry in the activity/audit feed.
     */
    private void onCompleted(AnalysisRun run) {
        int highRisk = run.getHighRiskCount() == null ? 0 : run.getHighRiskCount();
        if (highRisk > 0) {
            notificationService.notifyManagers(Notification.Type.HIGH_RISK_PROVIDER_DETECTED,
                    "High-risk provider detected",
                    "Analysis " + run.getAnalysisId() + " detected " + highRisk
                            + " high-risk provider(s). Please review.");
        }

        UserActivity activity = new UserActivity();
        activity.setUserId(null);
        activity.setUsername(run.getInitiatedBy());
        activity.setActivityType(UserActivity.Type.ANALYSIS_COMPLETED.name());
        activity.setDescription("Analysis " + run.getAnalysisId() + " (" + run.getMode()
                + ") completed with " + highRisk + " high-risk provider(s).");
        activityRepository.save(activity);
    }

    private void validateFlaskResponse(String status) {
        if (!"success".equals(status)) {
            throw new FlaskUnavailableException(
                    "The ML service did not return a successful result. Please check the uploaded files.");
        }
    }

    private void validateDatasetUpload(MultipartFile provider, MultipartFile beneficiary,
                                       MultipartFile inpatient, MultipartFile outpatient,
                                       MultipartFile zip, MultipartFile workbook) {
        if (zip != null && !zip.isEmpty()) {
            validateType(zip, "ZIP", ".zip");
            return;
        }
        if (workbook != null && !workbook.isEmpty()) {
            validateType(workbook, "Excel", ".xlsx", ".xls");
            return;
        }
        validateTabular(provider, "Provider");
        validateTabular(beneficiary, "Beneficiary");
        validateTabular(inpatient, "Inpatient");
        validateTabular(outpatient, "Outpatient");
    }

    private void validateUploadedFile(MultipartFile file, String label) {
        validateRequired(file, label);
        validateType(file, label, ".csv", ".xlsx", ".xls", ".zip");
    }

    private void validateTabular(MultipartFile file, String label) {
        validateRequired(file, label);
        validateType(file, label, ".csv", ".xlsx", ".xls", ".zip");
    }

    private void validateType(MultipartFile file, String label, String... allowed) {
        validateRequired(file, label);
        String lower = filename(file, label).toLowerCase();
        for (String ext : allowed) {
            if (lower.endsWith(ext)) {
                validateSize(file, label);
                return;
            }
        }
        throw new BadRequestException(label + " file must be a "
                + String.join(" or ", allowed) + " file.");
    }

    private String filename(MultipartFile file, String label) {
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            throw new BadRequestException(label + " file must have a name.");
        }
        return name;
    }

    private void validateRequired(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file is required.");
        }
    }

    private void validateSize(MultipartFile file, String label) {
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException(label + " file exceeds the maximum allowed size (200MB).");
        }
    }

    public GeographicMetadataDto parseMetadata(AnalysisRun run) {
        if (!StringUtils.hasText(run.getGeographicMetadataJson())) {
            return null;
        }
        try {
            Map<String, Object> map = objectMapper.readValue(
                    run.getGeographicMetadataJson(),
                    objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class));
            return new GeographicMetadataDto(
                    longOf(map.get("total_claims")),
                    longOf(map.get("claims_with_geography")),
                    longOf(map.get("claims_without_geography")),
                    doubleOf(map.get("geographic_coverage_percentage")),
                    intOf(map.get("states_found")),
                    intOf(map.get("counties_found"))
            );
        } catch (Exception ex) {
            return null;
        }
    }

    private static Long longOf(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static Double doubleOf(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    private static Integer intOf(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    private static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}
