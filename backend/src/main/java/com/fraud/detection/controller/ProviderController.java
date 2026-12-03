package com.fraud.detection.controller;

import com.fraud.detection.dto.provider.ProviderDetailDto;
import com.fraud.detection.dto.provider.ProviderPageResponse;
import com.fraud.detection.service.ProviderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/providers")
public class ProviderController {

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public ProviderPageResponse listProviders(
            @RequestParam(required = false) String analysisId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false, defaultValue = "riskScore") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String order,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        return providerService.listProviders(analysisId, search, riskLevel, sortBy, order, page, size);
    }

    @GetMapping("/{providerId}")
    public ProviderDetailDto getProvider(@PathVariable String providerId,
                                         @RequestParam(required = false) String analysisId) {
        return providerService.getProvider(providerId, analysisId);
    }
}
