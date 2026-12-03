package com.fraud.detection.controller;

import com.fraud.detection.dto.analysis.AnalysisDetailDto;
import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.service.AnalysisService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/full")
    public AnalysisDetailDto fullAnalysis(
            @RequestParam(value = "provider", required = false) MultipartFile provider,
            @RequestParam(value = "beneficiary", required = false) MultipartFile beneficiary,
            @RequestParam(value = "inpatient", required = false) MultipartFile inpatient,
            @RequestParam(value = "outpatient", required = false) MultipartFile outpatient,
            @RequestParam(value = "zip", required = false) MultipartFile zip,
            @RequestParam(value = "workbook", required = false) MultipartFile workbook) {
        return analysisService.runFullAnalysis(provider, beneficiary, inpatient, outpatient,
                zip, workbook, currentUsername());
    }

    @PostMapping("/quick")
    public AnalysisDetailDto quickAnalysis(@RequestParam("file") MultipartFile file) {
        return analysisService.runQuickAnalysis(file, currentUsername());
    }

    @GetMapping
    public List<AnalysisSummaryDto> listAnalyses() {
        return analysisService.listAnalyses();
    }

    @GetMapping("/{analysisId}")
    public AnalysisDetailDto getAnalysis(@PathVariable String analysisId) {
        return analysisService.getAnalysis(analysisId);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "anonymous" : authentication.getName();
    }
}
