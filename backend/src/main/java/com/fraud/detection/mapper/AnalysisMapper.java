package com.fraud.detection.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fraud.detection.dto.flask.FlaskCountyRow;
import com.fraud.detection.dto.flask.FlaskFullAnalysisResponse;
import com.fraud.detection.dto.flask.FlaskGeographicMetadata;
import com.fraud.detection.dto.flask.FlaskProviderResult;
import com.fraud.detection.dto.flask.FlaskQuickAnalysisResponse;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.flask.FlaskStateRow;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.GeographicCountyRow;
import com.fraud.detection.entity.GeographicStateRow;
import com.fraud.detection.entity.ProviderRiskResult;
import com.fraud.detection.entity.ShapFactor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts Flask ML responses into JPA entities for persistence.
 * No ML logic lives here - this only maps values produced by Flask.
 */
@Component
public class AnalysisMapper {

    private final ObjectMapper objectMapper;

    public AnalysisMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void applyFullResponse(AnalysisRun run, FlaskFullAnalysisResponse response) {
        applyCommon(run, response.mode(), response.rowsProcessed(), response.featureCount(),
                response.threshold(), response.predictionSummary(), response.riskSummary());

        if (response.topRiskProvider() != null) {
            run.setTopRiskProviderId(response.topRiskProvider().provider());
        }
        if (response.geographicAnalysis() != null) {
            run.setGeographicMetadataJson(toJson(response.geographicAnalysis().metadata()));
        }
    }

    public void applyQuickResponse(AnalysisRun run, FlaskQuickAnalysisResponse response) {
        applyCommon(run, response.mode(), response.rowsProcessed(), response.featureCount(),
                response.threshold(), response.predictionSummary(), response.riskSummary());

        if (response.topRiskResult() != null) {
            run.setTopRiskProviderId(response.topRiskResult().provider());
        }
    }

    private void applyCommon(AnalysisRun run, String mode, Integer rows, Integer features,
                             Double threshold, Map<String, Integer> predictionSummary,
                             Map<String, Integer> riskSummary) {
        run.setMode(mode);
        run.setRowsProcessed(rows);
        run.setFeatureCount(features);
        run.setThreshold(threshold);
        if (predictionSummary != null) {
            run.setFraudCount(predictionSummary.getOrDefault("Fraud", 0));
            run.setNotFraudCount(predictionSummary.getOrDefault("Not Fraud", 0));
        }
        if (riskSummary != null) {
            run.setHighRiskCount(riskSummary.getOrDefault("HIGH", 0));
            run.setMediumRiskCount(riskSummary.getOrDefault("MEDIUM", 0));
            run.setLowRiskCount(riskSummary.getOrDefault("LOW", 0));
        }
    }

    public List<ProviderRiskResult> toProviderResults(AnalysisRun run, List<FlaskProviderResult> results) {
        List<ProviderRiskResult> entities = new ArrayList<>();
        if (results == null) {
            return entities;
        }
        for (FlaskProviderResult r : results) {
            ProviderRiskResult e = new ProviderRiskResult();
            e.setAnalysisRun(run);
            e.setProviderId(r.provider());
            e.setFraudProbability(r.fraudProbability());
            e.setRiskScore(r.riskScore());
            e.setPrediction(r.prediction());
            e.setRiskLevel(r.riskLevel());
            entities.add(e);
        }
        return entities;
    }

    public List<ShapFactor> toAllShapFactors(AnalysisRun run,
                                             Map<String, List<FlaskShapFactor>> explanations) {
        List<ShapFactor> entities = new ArrayList<>();
        if (explanations == null) {
            return entities;
        }
        for (Map.Entry<String, List<FlaskShapFactor>> entry : explanations.entrySet()) {
            entities.addAll(toShapFactors(run, entry.getKey(), entry.getValue()));
        }
        return entities;
    }

    public List<ShapFactor> toShapFactors(AnalysisRun run, String providerId,
                                          List<FlaskShapFactor> factors) {
        List<ShapFactor> entities = new ArrayList<>();
        if (factors == null) {
            return entities;
        }
        for (FlaskShapFactor f : factors) {
            ShapFactor e = new ShapFactor();
            e.setAnalysisRun(run);
            e.setProviderId(providerId);
            e.setFeatureName(f.feature());
            e.setFeatureValue(f.featureValue());
            e.setShapValue(f.shapValue());
            e.setImpact(f.impact());
            entities.add(e);
        }
        return entities;
    }

    public List<GeographicStateRow> toStateRows(AnalysisRun run, List<FlaskStateRow> rows) {
        List<GeographicStateRow> entities = new ArrayList<>();
        if (rows == null) {
            return entities;
        }
        for (FlaskStateRow r : rows) {
            GeographicStateRow e = new GeographicStateRow();
            e.setAnalysisRun(run);
            e.setState(r.state());
            e.setClaimCount(r.claimCount());
            e.setInpatientClaims(r.inpatientClaims());
            e.setOutpatientClaims(r.outpatientClaims());
            e.setUniqueBeneficiaries(r.uniqueBeneficiaries());
            e.setUniqueProviders(r.uniqueProviders());
            e.setTotalReimbursement(r.totalReimbursement());
            e.setHighRiskProviderClaims(r.highRiskProviderClaims());
            e.setHighRiskProviders(r.highRiskProviders());
            entities.add(e);
        }
        return entities;
    }

    public List<GeographicCountyRow> toCountyRows(AnalysisRun run, List<FlaskCountyRow> rows) {
        List<GeographicCountyRow> entities = new ArrayList<>();
        if (rows == null) {
            return entities;
        }
        for (FlaskCountyRow r : rows) {
            GeographicCountyRow e = new GeographicCountyRow();
            e.setAnalysisRun(run);
            e.setState(r.state());
            e.setCounty(r.county());
            e.setClaimCount(r.claimCount());
            e.setUniqueBeneficiaries(r.uniqueBeneficiaries());
            e.setUniqueProviders(r.uniqueProviders());
            e.setTotalReimbursement(r.totalReimbursement());
            e.setHighRiskProviderClaims(r.highRiskProviderClaims());
            e.setHighRiskProviders(r.highRiskProviders());
            entities.add(e);
        }
        return entities;
    }

    private String toJson(FlaskGeographicMetadata metadata) {
        if (metadata == null) {
            return null;
        }
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("total_claims", metadata.totalClaims());
            map.put("claims_with_geography", metadata.claimsWithGeography());
            map.put("claims_without_geography", metadata.claimsWithoutGeography());
            map.put("geographic_coverage_percentage", metadata.geographicCoveragePercentage());
            map.put("states_found", metadata.statesFound());
            map.put("counties_found", metadata.countiesFound());
            return objectMapper.writeValueAsString(map);
        } catch (Exception ex) {
            return null;
        }
    }
}
