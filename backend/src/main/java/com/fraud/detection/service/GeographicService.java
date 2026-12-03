package com.fraud.detection.service;

import com.fraud.detection.dto.geographic.CountyRowDto;
import com.fraud.detection.dto.geographic.GeographicResponseDto;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicCountyRow;
import com.fraud.detection.entity.GeographicStateRow;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.AnalysisRunRepository;
import com.fraud.detection.repository.GeographicCountyRepository;
import com.fraud.detection.repository.GeographicStateRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class GeographicService {

    private final AnalysisRunRepository analysisRunRepository;
    private final GeographicStateRepository geographicStateRepository;
    private final GeographicCountyRepository geographicCountyRepository;
    private final AnalysisService analysisService;

    public GeographicService(AnalysisRunRepository analysisRunRepository,
                             GeographicStateRepository geographicStateRepository,
                             GeographicCountyRepository geographicCountyRepository,
                             AnalysisService analysisService) {
        this.analysisRunRepository = analysisRunRepository;
        this.geographicStateRepository = geographicStateRepository;
        this.geographicCountyRepository = geographicCountyRepository;
        this.analysisService = analysisService;
    }

    @Transactional(readOnly = true)
    public GeographicResponseDto getGeographic(String analysisId) {
        AnalysisRun run = resolveCompletedRun(analysisId);
        String latestRunMode = analysisRunRepository
                .findFirstByStatusOrderByCreatedAtDesc(AnalysisRun.Status.COMPLETED.name())
                .map(AnalysisRun::getMode)
                .orElse(null);

        if (run == null) {
            return new GeographicResponseDto(null, null, null, latestRunMode, null, List.of(), List.of());
        }

        List<StateRowDto> states = geographicStateRepository
                .findByAnalysisRunOrderByClaimCountDesc(run).stream()
                .map(StateRowDto::from).toList();

        List<CountyRowDto> counties = geographicCountyRepository
                .findByAnalysisRunOrderByClaimCountDesc(run).stream()
                .map(CountyRowDto::from).toList();

        return new GeographicResponseDto(
                run.getAnalysisId(),
                run.getMode(),
                run.getCreatedAt(),
                latestRunMode,
                analysisService.parseMetadata(run),
                states,
                counties
        );
    }

    private AnalysisRun resolveCompletedRun(String analysisId) {
        if (StringUtils.hasText(analysisId)) {
            return analysisRunRepository.findByAnalysisId(analysisId)
                    .filter(run -> AnalysisRun.Status.COMPLETED.name().equals(run.getStatus()))
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Analysis not found or not completed: " + analysisId));
        }
        List<AnalysisRun> withGeography = analysisRunRepository
                .findWithGeographyByStatus(AnalysisRun.Status.COMPLETED.name(), PageRequest.of(0, 1));
        return withGeography.isEmpty() ? null : withGeography.get(0);
    }
}
