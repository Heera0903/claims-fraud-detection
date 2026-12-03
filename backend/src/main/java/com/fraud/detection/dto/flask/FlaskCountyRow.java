package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FlaskCountyRow(
        @JsonProperty("State") String state,
        @JsonProperty("County") String county,
        @JsonProperty("Claim_Count") Long claimCount,
        @JsonProperty("Unique_Beneficiaries") Long uniqueBeneficiaries,
        @JsonProperty("Unique_Providers") Long uniqueProviders,
        @JsonProperty("Total_Reimbursement") Double totalReimbursement,
        @JsonProperty("High_Risk_Provider_Claims") Long highRiskProviderClaims,
        @JsonProperty("High_Risk_Providers") Long highRiskProviders
) {
}
