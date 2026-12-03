import pandas as pd
import numpy as np
import json

PROVIDER_FILE = "Test-1542969243754.csv"
BENEFICIARY_FILE = "Test_Beneficiarydata-1542969243754.csv"
INPATIENT_FILE = "Test_Inpatientdata-1542969243754.csv"
OUTPATIENT_FILE = "Test_Outpatientdata-1542969243754.csv"


print("Loading test datasets...")

provider_df = pd.read_csv(PROVIDER_FILE)
beneficiary_df = pd.read_csv(BENEFICIARY_FILE)
inpatient_df = pd.read_csv(INPATIENT_FILE)
outpatient_df = pd.read_csv(OUTPATIENT_FILE)


print("\n========== DATASET SHAPES ==========")

print("Provider      :", provider_df.shape)
print("Beneficiary   :", beneficiary_df.shape)
print("Inpatient     :", inpatient_df.shape)
print("Outpatient    :", outpatient_df.shape)


print("\n========== PROVIDER COLUMNS ==========")
print(provider_df.columns.tolist())

print("\n========== BENEFICIARY COLUMNS ==========")
print(beneficiary_df.columns.tolist())

print("\n========== INPATIENT COLUMNS ==========")
print(inpatient_df.columns.tolist())

print("\n========== OUTPATIENT COLUMNS ==========")
print(outpatient_df.columns.tolist())


from feature_engineering import create_provider_features


print("\n========== RUNNING FEATURE ENGINEERING ==========")

provider_features, X = create_provider_features(
    provider_df=provider_df,
    inpatient_df=inpatient_df,
    outpatient_df=outpatient_df,
    beneficiary_df=beneficiary_df
)

# ============================================================
# SAVE 43-FEATURE CSV FOR MODE 2 API TEST
# ============================================================

quick_input = X.copy()

quick_input.insert(
    0,
    "Provider",
    provider_features["Provider"].values
)

quick_input.to_csv(
    "test_features.csv",
    index=False
)

print(
    "\nSaved 43-feature input file: test_features.csv"
)

print(
    "Shape:",
    quick_input.shape
)

print("\n========== RESULT ==========")

print("Provider-level dataset shape :", provider_features.shape)
print("Model feature shape          :", X.shape)

print("\n========== MODEL FEATURES ==========")

print(X.columns.tolist())

print("\nNumber of features:", len(X.columns))

print("\nMissing values:")
print(X.isnull().sum().sum())

print("\nFirst 5 rows:")
print(X.head())

print("\n========== CHECKING features.json ==========")

with open("features.json", "r") as f:
    saved_features = json.load(f)

# Handle either a direct list or a dictionary containing features
if isinstance(saved_features, dict):
    saved_features = saved_features.get(
        "features",
        saved_features.get("feature_names")
    )

print("Features in features.json:", len(saved_features))
print("Features generated       :", len(X.columns))

print("\nExact feature order match:",
      list(X.columns) == saved_features)

if list(X.columns) != saved_features:

    print("\n========== DIFFERENCES ==========")

    for i, (generated, saved) in enumerate(
        zip(X.columns, saved_features)
    ):
        if generated != saved:
            print(
                f"Position {i}: "
                f"generated='{generated}' | "
                f"saved='{saved}'"
            )

else:
    print("SUCCESS: Feature names and order match exactly!")



# ============================================================
# TEST TRAINED XGBOOST MODEL
# ============================================================

import joblib


print("\n========== LOADING TRAINED MODEL ==========")

model = joblib.load("xgb_model.pkl")

print("Model loaded successfully!")
print("Model type:", type(model))


# ============================================================
# PREDICTION
# ============================================================

print("\n========== GENERATING PREDICTIONS ==========")

probabilities = model.predict_proba(X)[:, 1]

predictions = (probabilities >= 0.5).astype(int)


# ============================================================
# CREATE RESULTS
# ============================================================

results = provider_features[
    ["Provider"]
].copy()

results["Fraud_Probability"] = probabilities

results["Prediction"] = np.where(
    predictions == 1,
    "Fraud",
    "Not Fraud"
)


# ============================================================
# RISK LEVEL
# ============================================================

def get_risk_level(probability):

    if probability >= 0.75:
        return "HIGH"

    elif probability >= 0.50:
        return "MEDIUM"

    else:
        return "LOW"


results["Risk_Level"] = (
    results["Fraud_Probability"]
    .apply(get_risk_level)
)


# ============================================================
# DISPLAY SUMMARY
# ============================================================

print("\n========== PREDICTION SUMMARY ==========")

print(
    "Total providers:",
    len(results)
)

print(
    "\nPrediction distribution:"
)

print(
    results["Prediction"].value_counts()
)

print(
    "\nRisk distribution:"
)

print(
    results["Risk_Level"].value_counts()
)


# ============================================================
# TOP 20 HIGH-RISK PROVIDERS
# ============================================================

print(
    "\n========== TOP 20 HIGH-RISK PROVIDERS =========="
)

top_risk = results.sort_values(
    "Fraud_Probability",
    ascending=False
).head(20)

print(top_risk.to_string(index=False))


# ============================================================
# SAVE RESULTS
# ============================================================

results.to_csv(
    "test_predictions.csv",
    index=False
)

print(
    "\nSaved: test_predictions.csv"
)

# ============================================================
# SHAP EXPLANATION TEST
# ============================================================

import joblib
import shap
import numpy as np


print("\n========== LOADING SHAP EXPLAINER ==========")

explainer = joblib.load("explainer.pkl")

print("SHAP explainer loaded successfully!")
print("Explainer type:", type(explainer))


# ============================================================
# CALCULATE SHAP VALUES
# ============================================================

print("\n========== CALCULATING SHAP VALUES ==========")

shap_values = explainer.shap_values(X)

print("SHAP values shape:", np.array(shap_values).shape)
print("Test data shape:", X.shape)


# ============================================================
# HANDLE SHAP OUTPUT
# ============================================================

if isinstance(shap_values, list):
    shap_values_for_fraud = shap_values[1]
else:
    shap_values_for_fraud = shap_values


# ============================================================
# FIND TOP-RISK PROVIDER
# ============================================================

top_risk_index = results[
    "Fraud_Probability"
].idxmax()

top_provider = results.loc[
    top_risk_index,
    "Provider"
]

top_probability = results.loc[
    top_risk_index,
    "Fraud_Probability"
]

print("\n========== TOP-RISK PROVIDER ==========")

print("Provider:", top_provider)
print(
    "Fraud Probability:",
    f"{top_probability:.6f}"
)


# ============================================================
# GET SHAP VALUES FOR TOP-RISK PROVIDER
# ============================================================

provider_position = X.index.get_loc(
    top_risk_index
)

provider_shap = shap_values_for_fraud[
    provider_position
]


# ============================================================
# CREATE SHAP EXPLANATION TABLE
# ============================================================

shap_explanation = pd.DataFrame({
    "Feature": X.columns,
    "SHAP_Value": provider_shap,
    "Feature_Value": X.iloc[
        provider_position
    ].values
})

shap_explanation[
    "Absolute_SHAP"
] = shap_explanation[
    "SHAP_Value"
].abs()


# ============================================================
# TOP CONTRIBUTING FEATURES
# ============================================================

top_contributors = (
    shap_explanation
    .sort_values(
        "Absolute_SHAP",
        ascending=False
    )
    .head(10)
)


print(
    "\n========== TOP 10 SHAP CONTRIBUTORS =========="
)

print(
    top_contributors[
        [
            "Feature",
            "Feature_Value",
            "SHAP_Value"
        ]
    ].to_string(index=False)
)


# ============================================================
# SAVE SHAP RESULT
# ============================================================

shap_explanation.to_csv(
    "top_provider_shap.csv",
    index=False
)

print(
    "\nSaved: top_provider_shap.csv"
)