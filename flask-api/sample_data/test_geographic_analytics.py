import pandas as pd

from geographic_analytics import create_geographic_summary


# ============================================================
# FILE PATHS
# ============================================================

PROVIDER_PATH = "Test-1542969243754.csv"
BENEFICIARY_PATH = "Test_Beneficiarydata-1542969243754.csv"
INPATIENT_PATH = "Test_Inpatientdata-1542969243754.csv"
OUTPATIENT_PATH = "Test_Outpatientdata-1542969243754.csv"


# ============================================================
# LOAD DATA
# ============================================================

print("\n========== LOADING DATASETS ==========\n")

provider_df = pd.read_csv(PROVIDER_PATH)
beneficiary_df = pd.read_csv(BENEFICIARY_PATH)
inpatient_df = pd.read_csv(INPATIENT_PATH)
outpatient_df = pd.read_csv(OUTPATIENT_PATH)

print("Provider      :", provider_df.shape)
print("Beneficiary   :", beneficiary_df.shape)
print("Inpatient     :", inpatient_df.shape)
print("Outpatient    :", outpatient_df.shape)


# ============================================================
# CHECK GEOGRAPHIC COLUMNS
# ============================================================

print("\n========== CHECKING GEOGRAPHIC DATA ==========\n")

print("Beneficiary geographic columns:")

print(
    beneficiary_df[
        ["BeneID", "State", "County"]
    ].head(10)
)


# ============================================================
# CREATE SAMPLE PROVIDER PREDICTIONS
# ============================================================
#
# We are only testing geographic analytics here.
# We do NOT need to run XGBoost again.
#
# We create predictions for providers that actually
# appear in the claim datasets.
# ============================================================

print("\n========== PREPARING TEST PREDICTIONS ==========\n")

claim_providers = pd.concat(
    [
        inpatient_df["Provider"],
        outpatient_df["Provider"]
    ],
    ignore_index=True
).dropna().unique()

print(
    "Unique providers appearing in claims:",
    len(claim_providers)
)


# Create a sample prediction dataframe.

predictions_df = pd.DataFrame({
    "Provider": claim_providers,
    "Fraud_Probability": 0.20,
    "Prediction": "Not Fraud",
    "Risk_Level": "LOW"
})


# Mark the first few providers as HIGH risk
# only for testing the geographic aggregation.

high_risk_count = min(
    10,
    len(predictions_df)
)

predictions_df.loc[
    :high_risk_count - 1,
    "Fraud_Probability"
] = 0.90

predictions_df.loc[
    :high_risk_count - 1,
    "Prediction"
] = "Fraud"

predictions_df.loc[
    :high_risk_count - 1,
    "Risk_Level"
] = "HIGH"


print(
    "Test prediction rows:",
    len(predictions_df)
)

print(
    "\nRisk distribution:"
)

print(
    predictions_df["Risk_Level"]
    .value_counts()
)


# ============================================================
# RUN GEOGRAPHIC ANALYTICS
# ============================================================

print("\n========== RUNNING GEOGRAPHIC ANALYTICS ==========\n")

geographic_data = create_geographic_summary(
    beneficiary_df=beneficiary_df,
    inpatient_df=inpatient_df,
    outpatient_df=outpatient_df,
    predictions_df=predictions_df
)


# ============================================================
# METADATA
# ============================================================

print("\n========== GEOGRAPHIC METADATA ==========\n")

metadata = geographic_data["metadata"]

for key, value in metadata.items():
    print(f"{key}: {value}")


# ============================================================
# STATE SUMMARY
# ============================================================

print("\n========== STATE SUMMARY ==========\n")

state_df = pd.DataFrame(
    geographic_data["by_state"]
)

print(
    "Number of states:",
    len(state_df)
)

print("\nTop 20 states by claim count:\n")

print(
    state_df.head(20).to_string(
        index=False
    )
)


# ============================================================
# COUNTY SUMMARY
# ============================================================

print("\n========== COUNTY SUMMARY ==========\n")

county_df = pd.DataFrame(
    geographic_data["by_county"]
)

print(
    "Number of State-County combinations:",
    len(county_df)
)

print("\nTop 20 counties by claim count:\n")

print(
    county_df.head(20).to_string(
        index=False
    )
)


# ============================================================
# HIGH-RISK GEOGRAPHIC ANALYSIS
# ============================================================

print(
    "\n========== HIGH-RISK GEOGRAPHIC ANALYSIS ==========\n"
)

if not state_df.empty:

    high_risk_state_df = (
        state_df[
            state_df[
                "High_Risk_Provider_Claims"
            ] > 0
        ]
        .sort_values(
            "High_Risk_Provider_Claims",
            ascending=False
        )
    )

    print(
        "States associated with high-risk providers:\n"
    )

    print(
        high_risk_state_df[
            [
                "State",
                "Claim_Count",
                "High_Risk_Provider_Claims",
                "High_Risk_Providers",
                "Total_Reimbursement"
            ]
        ]
        .head(20)
        .to_string(index=False)
    )


# ============================================================
# SAVE RESULTS
# ============================================================

state_df.to_csv(
    "geographic_state_summary.csv",
    index=False
)

county_df.to_csv(
    "geographic_county_summary.csv",
    index=False
)

print(
    "\nSaved:"
)

print(
    "✓ geographic_state_summary.csv"
)

print(
    "✓ geographic_county_summary.csv"
)


# ============================================================
# BASIC VALIDATION
# ============================================================

print(
    "\n========== VALIDATION ==========\n"
)

required_state_columns = [
    "State",
    "Claim_Count",
    "Inpatient_Claims",
    "Outpatient_Claims",
    "Unique_Beneficiaries",
    "Unique_Providers",
    "Total_Reimbursement",
    "High_Risk_Provider_Claims",
    "High_Risk_Providers"
]

required_county_columns = [
    "State",
    "County",
    "Claim_Count",
    "Unique_Beneficiaries",
    "Unique_Providers",
    "Total_Reimbursement",
    "High_Risk_Provider_Claims",
    "High_Risk_Providers"
]


# Check State columns

missing_state_columns = [
    col
    for col in required_state_columns
    if col not in state_df.columns
]

if missing_state_columns:

    print(
        "❌ Missing State columns:",
        missing_state_columns
    )

else:

    print(
        "✓ State summary columns are correct"
    )


# Check County columns

missing_county_columns = [
    col
    for col in required_county_columns
    if col not in county_df.columns
]

if missing_county_columns:

    print(
        "❌ Missing County columns:",
        missing_county_columns
    )

else:

    print(
        "✓ County summary columns are correct"
    )


# Check whether geographic data was found

if metadata["claims_with_geography"] > 0:

    print(
        "✓ Geographic information successfully "
        "matched to claims"
    )

else:

    print(
        "❌ No geographic information matched "
        "to claims"
    )


print(
    "\n========== TEST COMPLETED ==========\n"
)