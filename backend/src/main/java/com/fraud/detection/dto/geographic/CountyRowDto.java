package com.fraud.detection.dto.geographic;

import com.fraud.detection.entity.GeographicCountyRow;

public record CountyRowDto(
        String state,
        String county,
        Long claimCount,
        Long uniqueBeneficiaries,
        Long uniqueProviders,
        Double totalReimbursement,
        Long highRiskProviderClaims,
        Long highRiskProviders
) {

    public static CountyRowDto from(GeographicCountyRow row) {
        return new CountyRowDto(
                row.getState(),
                row.getCounty(),
                row.getClaimCount(),
                row.getUniqueBeneficiaries(),
                row.getUniqueProviders(),
                row.getTotalReimbursement(),
                row.getHighRiskProviderClaims(),
                row.getHighRiskProviders()
        );
    }
}
