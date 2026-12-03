package com.fraud.detection.dto.flask;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FlaskStateRow(
        @JsonProperty("State") String state,
        @JsonProperty("Claim_Count") Long claimCount,
        @JsonProperty("Inpatient_Claims") Long inpatientClaims,
        @JsonProperty("Outpatient_Claims") Long outpatientClaims,
        @JsonProperty("Unique_Beneficiaries") Long uniqueBeneficiaries,
        @JsonProperty("Unique_Providers") Long uniqueProviders,
        @JsonProperty("Total_Reimbursement") Double totalReimbursement,
        @JsonProperty("High_Risk_Provider_Claims") Long highRiskProviderClaims,
        @JsonProperty("High_Risk_Providers") Long highRiskProviders
) {
}
