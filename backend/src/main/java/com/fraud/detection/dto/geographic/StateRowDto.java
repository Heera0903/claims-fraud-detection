package com.fraud.detection.dto.geographic;

import com.fraud.detection.entity.GeographicStateRow;

public record StateRowDto(
        String state,
        Long claimCount,
        Long inpatientClaims,
        Long outpatientClaims,
        Long uniqueBeneficiaries,
        Long uniqueProviders,
        Double totalReimbursement,
        Long highRiskProviderClaims,
        Long highRiskProviders
) {

    public static StateRowDto from(GeographicStateRow row) {
        return new StateRowDto(
                row.getState(),
                row.getClaimCount(),
                row.getInpatientClaims(),
                row.getOutpatientClaims(),
                row.getUniqueBeneficiaries(),
                row.getUniqueProviders(),
                row.getTotalReimbursement(),
                row.getHighRiskProviderClaims(),
                row.getHighRiskProviders()
        );
    }
}
