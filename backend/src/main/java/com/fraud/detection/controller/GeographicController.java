package com.fraud.detection.controller;

import com.fraud.detection.dto.geographic.GeographicResponseDto;
import com.fraud.detection.service.GeographicService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/geographic")
public class GeographicController {

    private final GeographicService geographicService;

    public GeographicController(GeographicService geographicService) {
        this.geographicService = geographicService;
    }

    @GetMapping("/state")
    public GeographicResponseDto stateSummary(@RequestParam(required = false) String analysisId) {
        return geographicService.getGeographic(analysisId);
    }

    @GetMapping("/county")
    public GeographicResponseDto countySummary(@RequestParam(required = false) String analysisId) {
        return geographicService.getGeographic(analysisId);
    }
}
