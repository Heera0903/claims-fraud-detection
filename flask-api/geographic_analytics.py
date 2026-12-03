"""
geographic_analytics.py

Geographic analytics for CTS-NPN Healthcare Claims Fraud Detection.

IMPORTANT:
- State and County are NOT ML model features.
- This module is used only for dashboard/analytics purposes.
- Geographic information comes from the Beneficiary dataset.
- Provider geography is NOT assumed.
- Results represent beneficiary geography associated with provider claims.

Relationship:

Beneficiary
    BeneID -> State, County
        |
        v
Inpatient / Outpatient Claims
    BeneID -> Provider
        |
        v
Provider-level ML Prediction
    Provider -> Risk Level

Therefore, this module reports:
"Claims associated with beneficiaries from State/County"
rather than:
"Provider is located in State/County".
"""

import pandas as pd
import numpy as np


# ============================================================
# REQUIRED COLUMNS
# ============================================================

BENEFICIARY_REQUIRED_COLUMNS = [
    "BeneID",
    "State",
    "County"
]

CLAIM_REQUIRED_COLUMNS = [
    "BeneID",
    "Provider"
]

REIMBURSEMENT_COLUMN = "InscClaimAmtReimbursed"


# ============================================================
# VALIDATION
# ============================================================

def _validate_beneficiary_columns(beneficiary_df):
    """
    Validate that the beneficiary dataset contains
    the columns required for geographic analysis.
    """

    missing = [
        col
        for col in BENEFICIARY_REQUIRED_COLUMNS
        if col not in beneficiary_df.columns
    ]

    if missing:
        raise ValueError(
            f"Beneficiary dataset is missing required "
            f"geographic columns: {missing}"
        )


def _validate_claim_columns(claim_df, dataset_name):
    """
    Validate claim dataset columns.
    """

    missing = [
        col
        for col in CLAIM_REQUIRED_COLUMNS
        if col not in claim_df.columns
    ]

    if missing:
        raise ValueError(
            f"{dataset_name} dataset is missing required "
            f"columns: {missing}"
        )


# ============================================================
# PREPARE BENEFICIARY GEOGRAPHY
# ============================================================

def prepare_beneficiary_geography(beneficiary_df):
    """
    Extract BeneID, State and County from the beneficiary dataset.

    State and County are converted to strings so that their
    original codes are preserved.
    """

    _validate_beneficiary_columns(beneficiary_df)

    geo = beneficiary_df[
        ["BeneID", "State", "County"]
    ].copy()

    # Preserve geographic codes as strings.
    geo["BeneID"] = geo["BeneID"].astype(str).str.strip()
    geo["State"] = geo["State"].astype(str).str.strip()
    geo["County"] = geo["County"].astype(str).str.strip()

    # Remove duplicate beneficiaries.
    geo = geo.drop_duplicates(
        subset=["BeneID"]
    )

    return geo


# ============================================================
# PREPARE CLAIM DATA
# ============================================================

def prepare_claim_data(claim_df, dataset_name):
    """
    Prepare inpatient/outpatient claim data.

    Adds a claim_type column so that we can distinguish
    inpatient and outpatient claims later.
    """

    _validate_claim_columns(
        claim_df,
        dataset_name
    )

    columns = [
        "BeneID",
        "Provider"
    ]

    if REIMBURSEMENT_COLUMN in claim_df.columns:
        columns.append(REIMBURSEMENT_COLUMN)

    claims = claim_df[columns].copy()

    claims["BeneID"] = (
        claims["BeneID"]
        .astype(str)
        .str.strip()
    )

    claims["Provider"] = (
        claims["Provider"]
        .astype(str)
        .str.strip()
    )

    # Make reimbursement numeric if available.
    if REIMBURSEMENT_COLUMN in claims.columns:
        claims[REIMBURSEMENT_COLUMN] = pd.to_numeric(
            claims[REIMBURSEMENT_COLUMN],
            errors="coerce"
        ).fillna(0)

    return claims


# ============================================================
# COMBINE INPATIENT + OUTPATIENT
# ============================================================

def combine_claims(
    inpatient_df,
    outpatient_df
):
    """
    Combine inpatient and outpatient claims.

    The resulting dataframe contains:

    BeneID
    Provider
    InscClaimAmtReimbursed
    Claim_Type
    """

    inpatient = prepare_claim_data(
        inpatient_df,
        "Inpatient"
    )

    outpatient = prepare_claim_data(
        outpatient_df,
        "Outpatient"
    )

    inpatient["Claim_Type"] = "Inpatient"
    outpatient["Claim_Type"] = "Outpatient"

    claims = pd.concat(
        [
            inpatient,
            outpatient
        ],
        ignore_index=True
    )

    return claims


# ============================================================
# ATTACH BENEFICIARY GEOGRAPHY TO CLAIMS
# ============================================================

def attach_geography_to_claims(
    claims_df,
    beneficiary_df
):
    """
    Join beneficiary State/County information onto claims
    using BeneID.

    IMPORTANT:
    This does NOT mean the provider is located in that State/County.

    It means the claim is associated with a beneficiary
    from that geographic location.
    """

    beneficiary_geo = prepare_beneficiary_geography(
        beneficiary_df
    )

    claims_geo = claims_df.merge(
        beneficiary_geo,
        on="BeneID",
        how="left"
    )

    # Track claims where geographic information was unavailable.
    claims_geo["Geography_Available"] = (
        claims_geo["State"].notna()
        & claims_geo["County"].notna()
    )

    return claims_geo


# ============================================================
# PREPARE ML PREDICTIONS
# ============================================================

def prepare_predictions(predictions_df):
    """
    Normalize provider-level ML prediction results.

    Expected columns include:

    Provider
    Fraud_Probability
    Prediction
    Risk_Level

    The function is flexible enough to accept slightly
    different column names from the Flask prediction pipeline.
    """

    predictions = predictions_df.copy()

    # --------------------------------------------------------
    # Provider column
    # --------------------------------------------------------

    if "Provider" not in predictions.columns:

        if "provider" in predictions.columns:
            predictions.rename(
                columns={"provider": "Provider"},
                inplace=True
            )

        else:
            raise ValueError(
                "Prediction results must contain "
                "'Provider'."
            )

    # --------------------------------------------------------
    # Risk Level
    # --------------------------------------------------------

    if "Risk_Level" not in predictions.columns:

        if "riskLevel" in predictions.columns:
            predictions.rename(
                columns={"riskLevel": "Risk_Level"},
                inplace=True
            )

        elif "risk_level" in predictions.columns:
            predictions.rename(
                columns={"risk_level": "Risk_Level"},
                inplace=True
            )

    # --------------------------------------------------------
    # Fraud Probability
    # --------------------------------------------------------

    if "Fraud_Probability" not in predictions.columns:

        if "fraudProbability" in predictions.columns:
            predictions.rename(
                columns={
                    "fraudProbability":
                    "Fraud_Probability"
                },
                inplace=True
            )

    # --------------------------------------------------------
    # Normalize provider IDs
    # --------------------------------------------------------

    predictions["Provider"] = (
        predictions["Provider"]
        .astype(str)
        .str.strip()
    )

    # --------------------------------------------------------
    # Normalize risk level
    # --------------------------------------------------------

    if "Risk_Level" in predictions.columns:

        predictions["Risk_Level"] = (
            predictions["Risk_Level"]
            .astype(str)
            .str.upper()
            .str.strip()
        )

    # --------------------------------------------------------
    # Normalize probability
    # --------------------------------------------------------

    if "Fraud_Probability" in predictions.columns:

        predictions["Fraud_Probability"] = pd.to_numeric(
            predictions["Fraud_Probability"],
            errors="coerce"
        )

    return predictions


# ============================================================
# STATE-LEVEL ANALYSIS
# ============================================================

def create_state_summary(
    claims_geo,
    predictions_df=None
):
    """
    Create state-level geographic analytics.

    Metrics:

    - Total claims
    - Inpatient claims
    - Outpatient claims
    - Unique beneficiaries
    - Unique providers
    - Total reimbursement
    - High-risk provider claims
    - High-risk providers
    """

    df = claims_geo.copy()

    # --------------------------------------------------------
    # Remove claims without geographic information
    # --------------------------------------------------------

    df = df[
        df["State"].notna()
        & df["County"].notna()
    ].copy()

    if df.empty:
        return pd.DataFrame(
            columns=[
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
        )

    # --------------------------------------------------------
    # Basic state aggregation
    # --------------------------------------------------------

    state_summary = (
        df.groupby("State")
        .agg(
            Claim_Count=(
                "Provider",
                "size"
            ),

            Unique_Beneficiaries=(
                "BeneID",
                "nunique"
            ),

            Unique_Providers=(
                "Provider",
                "nunique"
            )
        )
        .reset_index()
    )

    # --------------------------------------------------------
    # Inpatient / outpatient counts
    # --------------------------------------------------------

    inpatient_counts = (
        df[df["Claim_Type"] == "Inpatient"]
        .groupby("State")
        .size()
        .rename("Inpatient_Claims")
    )

    outpatient_counts = (
        df[df["Claim_Type"] == "Outpatient"]
        .groupby("State")
        .size()
        .rename("Outpatient_Claims")
    )

    state_summary = state_summary.merge(
        inpatient_counts,
        on="State",
        how="left"
    )

    state_summary = state_summary.merge(
        outpatient_counts,
        on="State",
        how="left"
    )

    state_summary[
        [
            "Inpatient_Claims",
            "Outpatient_Claims"
        ]
    ] = state_summary[
        [
            "Inpatient_Claims",
            "Outpatient_Claims"
        ]
    ].fillna(0)

    # --------------------------------------------------------
    # Total reimbursement
    # --------------------------------------------------------

    if REIMBURSEMENT_COLUMN in df.columns:

        reimbursement = (
            df.groupby("State")[
                REIMBURSEMENT_COLUMN
            ]
            .sum()
            .rename("Total_Reimbursement")
        )

        state_summary = state_summary.merge(
            reimbursement,
            on="State",
            how="left"
        )

    else:

        state_summary[
            "Total_Reimbursement"
        ] = 0.0

    # --------------------------------------------------------
    # High-risk provider analysis
    # --------------------------------------------------------

    if predictions_df is not None:

        predictions = prepare_predictions(
            predictions_df
        )

        if "Risk_Level" in predictions.columns:

            high_risk_providers = set(
                predictions.loc[
                    predictions["Risk_Level"] == "HIGH",
                    "Provider"
                ]
            )

            df["High_Risk_Provider"] = (
                df["Provider"]
                .isin(high_risk_providers)
            )

            high_risk_claims = (
                df[df["High_Risk_Provider"]]
                .groupby("State")
                .size()
                .rename(
                    "High_Risk_Provider_Claims"
                )
            )

            high_risk_provider_count = (
                df[
                    df["High_Risk_Provider"]
                ]
                .groupby("State")["Provider"]
                .nunique()
                .rename(
                    "High_Risk_Providers"
                )
            )

            state_summary = state_summary.merge(
                high_risk_claims,
                on="State",
                how="left"
            )

            state_summary = state_summary.merge(
                high_risk_provider_count,
                on="State",
                how="left"
            )

        else:

            state_summary[
                "High_Risk_Provider_Claims"
            ] = 0

            state_summary[
                "High_Risk_Providers"
            ] = 0

    else:

        state_summary[
            "High_Risk_Provider_Claims"
        ] = 0

        state_summary[
            "High_Risk_Providers"
        ] = 0

    # --------------------------------------------------------
    # Fill missing values
    # --------------------------------------------------------

    numeric_columns = [
        "Claim_Count",
        "Inpatient_Claims",
        "Outpatient_Claims",
        "Unique_Beneficiaries",
        "Unique_Providers",
        "Total_Reimbursement",
        "High_Risk_Provider_Claims",
        "High_Risk_Providers"
    ]

    for column in numeric_columns:

        if column in state_summary.columns:
            state_summary[column] = (
                state_summary[column]
                .fillna(0)
            )

    # --------------------------------------------------------
    # Sort by claim count
    # --------------------------------------------------------

    state_summary = state_summary.sort_values(
        "Claim_Count",
        ascending=False
    ).reset_index(drop=True)

    return state_summary


# ============================================================
# COUNTY-LEVEL ANALYSIS
# ============================================================

def create_county_summary(
    claims_geo,
    predictions_df=None
):
    """
    Create county-level geographic analytics.

    County is always reported together with State because
    county codes alone may not uniquely identify a location.
    """

    df = claims_geo.copy()

    df = df[
        df["State"].notna()
        & df["County"].notna()
    ].copy()

    if df.empty:
        return pd.DataFrame(
            columns=[
                "State",
                "County",
                "Claim_Count",
                "Unique_Beneficiaries",
                "Unique_Providers",
                "Total_Reimbursement",
                "High_Risk_Provider_Claims",
                "High_Risk_Providers"
            ]
        )

    # --------------------------------------------------------
    # Basic county aggregation
    # --------------------------------------------------------

    county_summary = (
        df.groupby(
            [
                "State",
                "County"
            ]
        )
        .agg(
            Claim_Count=(
                "Provider",
                "size"
            ),

            Unique_Beneficiaries=(
                "BeneID",
                "nunique"
            ),

            Unique_Providers=(
                "Provider",
                "nunique"
            )
        )
        .reset_index()
    )

    # --------------------------------------------------------
    # Reimbursement
    # --------------------------------------------------------

    if REIMBURSEMENT_COLUMN in df.columns:

        reimbursement = (
            df.groupby(
                [
                    "State",
                    "County"
                ]
            )[REIMBURSEMENT_COLUMN]
            .sum()
            .rename(
                "Total_Reimbursement"
            )
        )

        county_summary = county_summary.merge(
            reimbursement,
            on=[
                "State",
                "County"
            ],
            how="left"
        )

    else:

        county_summary[
            "Total_Reimbursement"
        ] = 0.0

    # --------------------------------------------------------
    # High-risk provider analysis
    # --------------------------------------------------------

    if predictions_df is not None:

        predictions = prepare_predictions(
            predictions_df
        )

        if "Risk_Level" in predictions.columns:

            high_risk_providers = set(
                predictions.loc[
                    predictions["Risk_Level"] == "HIGH",
                    "Provider"
                ]
            )

            df["High_Risk_Provider"] = (
                df["Provider"]
                .isin(high_risk_providers)
            )

            high_risk_claims = (
                df[df["High_Risk_Provider"]]
                .groupby(
                    [
                        "State",
                        "County"
                    ]
                )
                .size()
                .rename(
                    "High_Risk_Provider_Claims"
                )
            )

            high_risk_provider_count = (
                df[
                    df["High_Risk_Provider"]
                ]
                .groupby(
                    [
                        "State",
                        "County"
                    ]
                )["Provider"]
                .nunique()
                .rename(
                    "High_Risk_Providers"
                )
            )

            county_summary = county_summary.merge(
                high_risk_claims,
                on=[
                    "State",
                    "County"
                ],
                how="left"
            )

            county_summary = county_summary.merge(
                high_risk_provider_count,
                on=[
                    "State",
                    "County"
                ],
                how="left"
            )

        else:

            county_summary[
                "High_Risk_Provider_Claims"
            ] = 0

            county_summary[
                "High_Risk_Providers"
            ] = 0

    else:

        county_summary[
            "High_Risk_Provider_Claims"
        ] = 0

        county_summary[
            "High_Risk_Providers"
        ] = 0

    # --------------------------------------------------------
    # Fill missing values
    # --------------------------------------------------------

    numeric_columns = [
        "Claim_Count",
        "Unique_Beneficiaries",
        "Unique_Providers",
        "Total_Reimbursement",
        "High_Risk_Provider_Claims",
        "High_Risk_Providers"
    ]

    for column in numeric_columns:

        if column in county_summary.columns:
            county_summary[column] = (
                county_summary[column]
                .fillna(0)
            )

    # --------------------------------------------------------
    # Sort by claim count
    # --------------------------------------------------------

    county_summary = county_summary.sort_values(
        "Claim_Count",
        ascending=False
    ).reset_index(drop=True)

    return county_summary


# ============================================================
# MAIN FUNCTION
# ============================================================

def create_geographic_summary(
    beneficiary_df,
    inpatient_df,
    outpatient_df,
    predictions_df=None
):
    """
    MAIN FUNCTION.

    Creates complete geographic analytics from:

    beneficiary_df
    inpatient_df
    outpatient_df
    predictions_df

    Returns a dictionary containing:

    - state-level summary
    - county-level summary
    - metadata

    IMPORTANT:
    Geographic analysis does NOT modify the ML features.
    """

    # --------------------------------------------------------
    # Validate input data
    # --------------------------------------------------------

    if beneficiary_df is None:
        raise ValueError(
            "Beneficiary dataset is required."
        )

    if inpatient_df is None:
        raise ValueError(
            "Inpatient dataset is required."
        )

    if outpatient_df is None:
        raise ValueError(
            "Outpatient dataset is required."
        )

    # --------------------------------------------------------
    # Prepare claims
    # --------------------------------------------------------

    claims = combine_claims(
        inpatient_df,
        outpatient_df
    )

    # --------------------------------------------------------
    # Attach geography
    # --------------------------------------------------------

    claims_geo = attach_geography_to_claims(
        claims,
        beneficiary_df
    )

    # --------------------------------------------------------
    # State summary
    # --------------------------------------------------------

    state_summary = create_state_summary(
        claims_geo,
        predictions_df
    )

    # --------------------------------------------------------
    # County summary
    # --------------------------------------------------------

    county_summary = create_county_summary(
        claims_geo,
        predictions_df
    )

    # --------------------------------------------------------
    # Metadata
    # --------------------------------------------------------

    total_claims = len(claims_geo)

    claims_with_geo = int(
        claims_geo["Geography_Available"].sum()
    )

    claims_without_geo = (
        total_claims - claims_with_geo
    )

    metadata = {
        "total_claims": int(total_claims),

        "claims_with_geography": int(
            claims_with_geo
        ),

        "claims_without_geography": int(
            claims_without_geo
        ),

        "geographic_coverage_percentage": (
            round(
                (
                    claims_with_geo /
                    total_claims *
                    100
                )
                if total_claims > 0
                else 0,
                2
            )
        ),

        "states_found": int(
            claims_geo["State"]
            .dropna()
            .nunique()
        ),

        "counties_found": int(
            claims_geo[
                ["State", "County"]
            ]
            .drop_duplicates()
            .shape[0]
        )
    }

    # --------------------------------------------------------
    # Return
    # --------------------------------------------------------

    return {
        "by_state": state_summary.to_dict(
            orient="records"
        ),

        "by_county": county_summary.to_dict(
            orient="records"
        ),

        "metadata": metadata
    }


# ============================================================
# SIMPLE TEST
# ============================================================

if __name__ == "__main__":

    print(
        "geographic_analytics.py loaded successfully."
    )

    print(
        "This module provides geographic analytics "
        "using beneficiary State/County data."
    )

    print(
        "It does NOT modify the 43 XGBoost features."
    )