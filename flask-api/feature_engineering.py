import pandas as pd
import numpy as np


# ============================================================
# FINAL 43 FEATURES USED BY THE TRAINED XGBOOST MODEL
# ============================================================

FINAL_FEATURES = [
    "inpatient_claim_count",
    "inpatient_total_reimbursement",
    "inpatient_avg_reimbursement",
    "inpatient_max_reimbursement",
    "inpatient_unique_beneficiaries",

    "outpatient_claim_count",
    "outpatient_total_reimbursement",
    "outpatient_avg_reimbursement",
    "outpatient_max_reimbursement",
    "outpatient_unique_beneficiaries",

    "total_unique_beneficiaries",

    "avg_beneficiary_age",
    "avg_part_a_months",
    "avg_part_b_months",
    "avg_ip_annual_reimbursement",
    "avg_ip_annual_deductible",
    "avg_op_annual_reimbursement",
    "avg_op_annual_deductible",

    "diabetes_rate",
    "heart_failure_rate",
    "kidney_disease_rate",
    "cancer_rate",
    "depression_rate",
    "stroke_rate",

    "avg_chronic_condition_count",
    "max_chronic_condition_count",

    "male_beneficiary_ratio",
    "renal_disease_rate",

    "claims_per_beneficiary",
    "reimbursement_per_claim",
    "reimbursement_per_beneficiary",
    "inpatient_claim_ratio",

    "inpatient_avg_diagnoses_per_claim",
    "inpatient_max_diagnoses_per_claim",
    "inpatient_avg_procedures_per_claim",
    "inpatient_max_procedures_per_claim",

    "outpatient_avg_diagnoses_per_claim",
    "outpatient_max_diagnoses_per_claim",
    "outpatient_avg_procedures_per_claim",
    "outpatient_max_procedures_per_claim",

    "avg_length_of_stay",
    "max_length_of_stay",
    "min_length_of_stay"
]


# ============================================================
# FEATURE ENGINEERING
# ============================================================

def create_provider_features(
    provider_df,
    inpatient_df,
    outpatient_df,
    beneficiary_df
):
    """
    Convert the four raw healthcare datasets into the
    exact 43 provider-level features expected by the
    trained XGBoost model.

    This follows the feature-engineering logic used
    during model training.
    """

    # --------------------------------------------------------
    # Make copies so original dataframes are not modified
    # --------------------------------------------------------

    provider_df = provider_df.copy()
    inpatient_df = inpatient_df.copy()
    outpatient_df = outpatient_df.copy()
    beneficiary_df = beneficiary_df.copy()


    # ========================================================
    # 1. INPATIENT PROVIDER FEATURES
    # ========================================================

    inpatient_features = (
        inpatient_df
        .groupby("Provider")
        .agg(
            inpatient_claim_count=("ClaimID", "nunique"),
            inpatient_total_reimbursement=(
                "InscClaimAmtReimbursed", "sum"
            ),
            inpatient_avg_reimbursement=(
                "InscClaimAmtReimbursed", "mean"
            ),
            inpatient_max_reimbursement=(
                "InscClaimAmtReimbursed", "max"
            ),
            inpatient_unique_beneficiaries=(
                "BeneID", "nunique"
            )
        )
        .reset_index()
    )


    # ========================================================
    # 2. OUTPATIENT PROVIDER FEATURES
    # ========================================================

    outpatient_features = (
        outpatient_df
        .groupby("Provider")
        .agg(
            outpatient_claim_count=("ClaimID", "nunique"),
            outpatient_total_reimbursement=(
                "InscClaimAmtReimbursed", "sum"
            ),
            outpatient_avg_reimbursement=(
                "InscClaimAmtReimbursed", "mean"
            ),
            outpatient_max_reimbursement=(
                "InscClaimAmtReimbursed", "max"
            ),
            outpatient_unique_beneficiaries=(
                "BeneID", "nunique"
            )
        )
        .reset_index()
    )


    # ========================================================
    # 3. MERGE INPATIENT + OUTPATIENT
    # ========================================================

    provider_features = pd.merge(
        inpatient_features,
        outpatient_features,
        on="Provider",
        how="outer"
    )


    # ========================================================
    # 4. UNIQUE BENEFICIARIES ACROSS BOTH CLAIM TYPES
    # ========================================================

    inpatient_bene = (
        inpatient_df[["Provider", "BeneID"]]
        .drop_duplicates()
    )

    outpatient_bene = (
        outpatient_df[["Provider", "BeneID"]]
        .drop_duplicates()
    )

    all_provider_bene = pd.concat(
        [inpatient_bene, outpatient_bene],
        ignore_index=True
    ).drop_duplicates()

    true_beneficiary_count = (
        all_provider_bene
        .groupby("Provider")["BeneID"]
        .nunique()
        .reset_index(
            name="total_unique_beneficiaries"
        )
    )

    provider_features = pd.merge(
        provider_features,
        true_beneficiary_count,
        on="Provider",
        how="left"
    )

    provider_features[
        "total_unique_beneficiaries"
    ] = provider_features[
        "total_unique_beneficiaries"
    ].fillna(0)


    # ========================================================
    # 5. PROVIDER-BENEFICIARY MERGE
    # ========================================================

    provider_beneficiary = pd.merge(
        all_provider_bene,
        beneficiary_df,
        on="BeneID",
        how="left"
    )


    # ========================================================
    # 6. AGE
    # ========================================================

    provider_beneficiary["DOB"] = pd.to_datetime(
        provider_beneficiary["DOB"],
        errors="coerce"
    )

    reference_date = pd.Timestamp("2009-12-31")

    provider_beneficiary["age"] = (
        (
            reference_date
            - provider_beneficiary["DOB"]
        ).dt.days / 365.25
    )


    # ========================================================
    # 7. CHRONIC CONDITIONS
    # ========================================================

    chronic_cols = [
        "ChronicCond_Alzheimer",
        "ChronicCond_Heartfailure",
        "ChronicCond_KidneyDisease",
        "ChronicCond_Cancer",
        "ChronicCond_ObstrPulmonary",
        "ChronicCond_Depression",
        "ChronicCond_Diabetes",
        "ChronicCond_IschemicHeart",
        "ChronicCond_Osteoporasis",
        "ChronicCond_rheumatoidarthritis",
        "ChronicCond_stroke"
    ]

    for col in chronic_cols:
        provider_beneficiary[col] = (
            provider_beneficiary[col] == 1
        ).astype(int)


    # ========================================================
    # 8. BENEFICIARY FEATURES
    # ========================================================

    beneficiary_features = (
        provider_beneficiary
        .groupby("Provider")
        .agg(
            avg_beneficiary_age=("age", "mean"),

            avg_part_a_months=(
                "NoOfMonths_PartACov", "mean"
            ),

            avg_part_b_months=(
                "NoOfMonths_PartBCov", "mean"
            ),

            avg_ip_annual_reimbursement=(
                "IPAnnualReimbursementAmt", "mean"
            ),

            avg_ip_annual_deductible=(
                "IPAnnualDeductibleAmt", "mean"
            ),

            avg_op_annual_reimbursement=(
                "OPAnnualReimbursementAmt", "mean"
            ),

            avg_op_annual_deductible=(
                "OPAnnualDeductibleAmt", "mean"
            ),

            diabetes_rate=(
                "ChronicCond_Diabetes", "mean"
            ),

            heart_failure_rate=(
                "ChronicCond_Heartfailure", "mean"
            ),

            kidney_disease_rate=(
                "ChronicCond_KidneyDisease", "mean"
            ),

            cancer_rate=(
                "ChronicCond_Cancer", "mean"
            ),

            depression_rate=(
                "ChronicCond_Depression", "mean"
            ),

            stroke_rate=(
                "ChronicCond_stroke", "mean"
            )
        )
        .reset_index()
    )

    provider_features = pd.merge(
        provider_features,
        beneficiary_features,
        on="Provider",
        how="left"
    )


    # ========================================================
    # 9. CHRONIC CONDITION COUNT
    # ========================================================

    provider_beneficiary[
        "chronic_condition_count"
    ] = provider_beneficiary[
        chronic_cols
    ].sum(axis=1)

    chronic_features = (
        provider_beneficiary
        .groupby("Provider")
        .agg(
            avg_chronic_condition_count=(
                "chronic_condition_count", "mean"
            ),
            max_chronic_condition_count=(
                "chronic_condition_count", "max"
            )
        )
        .reset_index()
    )

    provider_features = pd.merge(
        provider_features,
        chronic_features,
        on="Provider",
        how="left"
    )


    # ========================================================
    # 10. GENDER
    # ========================================================

    gender_features = (
        provider_beneficiary
        .groupby("Provider")
        .agg(
            male_beneficiary_ratio=(
                "Gender",
                lambda x: (x == 1).mean()
            ),
            female_beneficiary_ratio=(
                "Gender",
                lambda x: (x == 2).mean()
            )
        )
        .reset_index()
    )

    provider_features = pd.merge(
        provider_features,
        gender_features,
        on="Provider",
        how="left"
    )


    # ========================================================
    # 11. RENAL DISEASE
    # ========================================================

    provider_beneficiary["renal_disease"] = (
        provider_beneficiary[
            "RenalDiseaseIndicator"
        ] == "Y"
    ).astype(int)

    renal_features = (
        provider_beneficiary
        .groupby("Provider")
        .agg(
            renal_disease_rate=(
                "renal_disease", "mean"
            )
        )
        .reset_index()
    )

    provider_features = pd.merge(
        provider_features,
        renal_features,
        on="Provider",
        how="left"
    )


    # ========================================================
    # 12. TOTAL CLAIM COUNT
    # ========================================================

    provider_features["total_claim_count"] = (
        provider_features[
            "inpatient_claim_count"
        ]
        +
        provider_features[
            "outpatient_claim_count"
        ]
    )


    # ========================================================
    # 13. CLAIMS PER BENEFICIARY
    # ========================================================

    provider_features["claims_per_beneficiary"] = (
        provider_features["total_claim_count"]
        /
        provider_features[
            "total_unique_beneficiaries"
        ].replace(0, np.nan)
    ).fillna(0)


    # ========================================================
    # 14. TOTAL REIMBURSEMENT
    # ========================================================

    provider_features["total_reimbursement"] = (
        provider_features[
            "inpatient_total_reimbursement"
        ]
        +
        provider_features[
            "outpatient_total_reimbursement"
        ]
    )


    # ========================================================
    # 15. REIMBURSEMENT PER CLAIM
    # ========================================================

    provider_features["reimbursement_per_claim"] = (
        provider_features[
            "total_reimbursement"
        ]
        /
        provider_features[
            "total_claim_count"
        ].replace(0, np.nan)
    ).fillna(0)


    # ========================================================
    # 16. REIMBURSEMENT PER BENEFICIARY
    # ========================================================

    provider_features[
        "reimbursement_per_beneficiary"
    ] = (
        provider_features[
            "total_reimbursement"
        ]
        /
        provider_features[
            "total_unique_beneficiaries"
        ].replace(0, np.nan)
    ).fillna(0)


    # ========================================================
    # 17. INPATIENT CLAIM RATIO
    # ========================================================

    provider_features["inpatient_claim_ratio"] = (
        provider_features[
            "inpatient_claim_count"
        ]
        /
        provider_features[
            "total_claim_count"
        ].replace(0, np.nan)
    ).fillna(0)


    # ========================================================
    # 18. DIAGNOSIS COUNTS
    # ========================================================

    inpatient_diagnosis_cols = [
        f"ClmDiagnosisCode_{i}"
        for i in range(1, 11)
    ]

    outpatient_diagnosis_cols = [
        f"ClmDiagnosisCode_{i}"
        for i in range(1, 11)
    ]

    inpatient_df["diagnosis_count"] = (
        inpatient_df[
            inpatient_diagnosis_cols
        ]
        .notna()
        .sum(axis=1)
    )

    outpatient_df["diagnosis_count"] = (
        outpatient_df[
            outpatient_diagnosis_cols
        ]
        .notna()
        .sum(axis=1)
    )


    # ========================================================
    # 19. PROCEDURE COUNTS
    # ========================================================

    inpatient_procedure_cols = [
        f"ClmProcedureCode_{i}"
        for i in range(1, 7)
    ]

    outpatient_procedure_cols = [
        f"ClmProcedureCode_{i}"
        for i in range(1, 7)
    ]

    inpatient_df["procedure_count"] = (
        inpatient_df[
            inpatient_procedure_cols
        ]
        .notna()
        .sum(axis=1)
    )

    outpatient_df["procedure_count"] = (
        outpatient_df[
            outpatient_procedure_cols
        ]
        .notna()
        .sum(axis=1)
    )


    # ========================================================
    # 20. INPATIENT COMPLEXITY
    # ========================================================

    inpatient_complexity = (
        inpatient_df
        .groupby("Provider")
        .agg(
            inpatient_avg_diagnoses_per_claim=(
                "diagnosis_count", "mean"
            ),
            inpatient_max_diagnoses_per_claim=(
                "diagnosis_count", "max"
            ),
            inpatient_avg_procedures_per_claim=(
                "procedure_count", "mean"
            ),
            inpatient_max_procedures_per_claim=(
                "procedure_count", "max"
            )
        )
        .reset_index()
    )


    # ========================================================
    # 21. OUTPATIENT COMPLEXITY
    # ========================================================

    outpatient_complexity = (
        outpatient_df
        .groupby("Provider")
        .agg(
            outpatient_avg_diagnoses_per_claim=(
                "diagnosis_count", "mean"
            ),
            outpatient_max_diagnoses_per_claim=(
                "diagnosis_count", "max"
            ),
            outpatient_avg_procedures_per_claim=(
                "procedure_count", "mean"
            ),
            outpatient_max_procedures_per_claim=(
                "procedure_count", "max"
            )
        )
        .reset_index()
    )


    provider_features = pd.merge(
        provider_features,
        inpatient_complexity,
        on="Provider",
        how="left"
    )

    provider_features = pd.merge(
        provider_features,
        outpatient_complexity,
        on="Provider",
        how="left"
    )


    complexity_cols = [
        col
        for col in provider_features.columns
        if "diagnoses_per_claim" in col
        or "procedures_per_claim" in col
    ]

    provider_features[
        complexity_cols
    ] = provider_features[
        complexity_cols
    ].fillna(0)


    # ========================================================
    # 22. LENGTH OF STAY
    # ========================================================

    inpatient_df["AdmissionDt"] = pd.to_datetime(
        inpatient_df["AdmissionDt"],
        errors="coerce"
    )

    inpatient_df["DischargeDt"] = pd.to_datetime(
        inpatient_df["DischargeDt"],
        errors="coerce"
    )

    inpatient_df["length_of_stay"] = (
        inpatient_df["DischargeDt"]
        -
        inpatient_df["AdmissionDt"]
    ).dt.days


    inpatient_los_features = (
        inpatient_df
        .groupby("Provider")
        .agg(
            avg_length_of_stay=(
                "length_of_stay", "mean"
            ),
            max_length_of_stay=(
                "length_of_stay", "max"
            ),
            min_length_of_stay=(
                "length_of_stay", "min"
            )
        )
        .reset_index()
    )

    provider_features = pd.merge(
        provider_features,
        inpatient_los_features,
        on="Provider",
        how="left"
    )


    # ========================================================
    # 23. FINAL MISSING-VALUE HANDLING
    # ========================================================

    provider_features[
        FINAL_FEATURES
    ] = provider_features[
        FINAL_FEATURES
    ].fillna(0)


    # ========================================================
    # 24. REMOVE HIGH-CORRELATION FEATURES
    #
    # Same removals used before final model training:
    # ========================================================

    # female_beneficiary_ratio
    # outpatient_claim_ratio
    # total_claim_count
    # total_reimbursement

    # They are simply not selected below.


    # ========================================================
    # 25. SELECT EXACT 43 FEATURES
    # ========================================================

    missing_features = [
        feature
        for feature in FINAL_FEATURES
        if feature not in provider_features.columns
    ]

    if missing_features:
        raise ValueError(
            f"Feature engineering failed. "
            f"Missing features: {missing_features}"
        )


    X = provider_features[
        FINAL_FEATURES
    ].copy()


    # ========================================================
    # 26. FINAL SAFETY CHECK
    # ========================================================

    if X.shape[1] != 43:
        raise ValueError(
            f"Expected 43 features, "
            f"but generated {X.shape[1]}"
        )

    if list(X.columns) != FINAL_FEATURES:
        raise ValueError(
            "Feature order does not match "
            "the trained model."
        )


    return provider_features, X

