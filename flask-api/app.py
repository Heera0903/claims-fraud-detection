from flask import Flask, jsonify, request
from flask_cors import CORS

import joblib
import json
import pandas as pd
import numpy as np

from feature_engineering import create_provider_features
from geographic_analytics import create_geographic_summary


app = Flask(__name__)
CORS(app)


# ============================================================
# LOAD MODEL ARTIFACTS
# ============================================================

MODEL_PATH = "xgb_model.pkl"
EXPLAINER_PATH = "explainer.pkl"
FEATURES_PATH = "features.json"


try:

    model = joblib.load(MODEL_PATH)

    print("✓ XGBoost model loaded successfully")


    explainer = joblib.load(EXPLAINER_PATH)

    print("✓ SHAP explainer loaded successfully")


    with open(FEATURES_PATH, "r") as f:

        feature_names = json.load(f)


    print(
        f"✓ Feature list loaded: "
        f"{len(feature_names)} features"
    )


except Exception as e:

    print("❌ Error loading model artifacts:")

    print(e)

    raise


# ============================================================
# COMMON SETTINGS
# ============================================================

THRESHOLD = 0.50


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


# ============================================================
# SHAP EXPLANATION
# ============================================================

def get_shap_values(X_input):

    """
    Compute SHAP values for every row in X_input.
    """

    shap_values = explainer.shap_values(X_input)


    # Handle different SHAP output formats

    if isinstance(shap_values, list):

        shap_values = shap_values[1]


    return shap_values


def get_shap_explanation(
    X_input,
    row_position,
    top_n=10
):

    """
    Generate SHAP explanation for one provider.
    """

    shap_values = get_shap_values(X_input)


    shap_row = shap_values[row_position]


    return build_shap_reasons(
        X_input,
        shap_row,
        row_position,
        top_n
    )


def get_all_shap_explanations(
    X_input,
    provider_ids,
    top_n=10
):

    """
    Generate SHAP explanations for every provider.

    provider_ids must be aligned with the rows of X_input.
    """

    shap_values = get_shap_values(X_input)


    explanations = {}


    for i, provider_id in enumerate(provider_ids):

        shap_row = shap_values[i]


        explanations[str(provider_id)] = (
            build_shap_reasons(
                X_input,
                shap_row,
                i,
                top_n
            )
        )


    return explanations


def build_shap_reasons(
    X_input,
    shap_row,
    row_position,
    top_n=10
):

    """
    Build the top-n SHAP factors for a single row.
    """

    explanation = pd.DataFrame({

        "Feature": X_input.columns,

        "SHAP_Value": shap_row,

        "Feature_Value":
            X_input.iloc[
                row_position
            ].values

    })


    explanation["Absolute_SHAP"] = (
        explanation["SHAP_Value"].abs()
    )


    explanation = (

        explanation

        .sort_values(
            "Absolute_SHAP",
            ascending=False
        )

        .head(top_n)

    )


    reasons = []


    for _, row in explanation.iterrows():

        reasons.append({

            "Feature":
                row["Feature"],

            "Feature_Value":
                float(
                    row["Feature_Value"]
                ),

            "SHAP_Value":
                float(
                    row["SHAP_Value"]
                ),

            "Impact": (

                "Increases fraud risk"

                if row["SHAP_Value"] > 0

                else "Decreases fraud risk"

            )

        })


    return reasons


# ============================================================
# HEALTH CHECK
# ============================================================

@app.route(
    "/health",
    methods=["GET"]
)
def health():

    return jsonify({

        "status": "healthy",

        "model_loaded":
            model is not None,

        "explainer_loaded":
            explainer is not None,

        "feature_count":
            len(feature_names),

        "features_loaded":
            len(feature_names) == 43,

        "risk_thresholds": {

            "low":
                "0% - 49.99%",

            "medium":
                "50% - 74.99%",

            "high":
                "75% - 100%"

        }

    })


# ============================================================
# HOME
# ============================================================

@app.route(
    "/",
    methods=["GET"]
)
def home():

    return jsonify({

        "message":
            "CTS NPN Fraud Detection API",

        "status":
            "running",

        "available_modes": [

            "full_analysis",

            "quick_analysis"

        ],

        "endpoints": {

            "full_analysis":
                "/analyze",

            "quick_analysis":
                "/predict-csv",

            "health":
                "/health"

        }

    })


# ============================================================
# MODE 1
# FULL ANALYSIS
#
# Upload:
#   Provider CSV
#   Beneficiary CSV
#   Inpatient CSV
#   Outpatient CSV
#
# Flow:
#
#   Raw data
#      ↓
#   Feature engineering
#      ↓
#   43 features
#      ↓
#   XGBoost
#      ↓
#   SHAP
#      ↓
#   Geographic Analytics
# ============================================================

@app.route(
    "/analyze",
    methods=["POST"]
)
def analyze():

    try:

        # ----------------------------------------------------
        # 1. CHECK REQUIRED FILES
        # ----------------------------------------------------

        required_files = {

            "provider":
                "Provider CSV",

            "beneficiary":
                "Beneficiary CSV",

            "inpatient":
                "Inpatient CSV",

            "outpatient":
                "Outpatient CSV"

        }


        missing_files = [

            key

            for key in required_files

            if key not in request.files

        ]


        if missing_files:

            return jsonify({

                "status":
                    "error",

                "error":
                    "Missing required CSV files.",

                "missing_files":
                    missing_files

            }), 400


        # ----------------------------------------------------
        # 2. READ CSV FILES
        # ----------------------------------------------------

        provider_df = pd.read_csv(

            request.files["provider"]

        )


        beneficiary_df = pd.read_csv(

            request.files["beneficiary"]

        )


        inpatient_df = pd.read_csv(

            request.files["inpatient"]

        )


        outpatient_df = pd.read_csv(

            request.files["outpatient"]

        )


        print(
            "\n========== FULL ANALYSIS =========="
        )


        print(

            "Provider:",

            provider_df.shape

        )


        print(

            "Beneficiary:",

            beneficiary_df.shape

        )


        print(

            "Inpatient:",

            inpatient_df.shape

        )


        print(

            "Outpatient:",

            outpatient_df.shape

        )


        # ----------------------------------------------------
        # 3. FEATURE ENGINEERING
        # ----------------------------------------------------

        provider_features, X_input = (

            create_provider_features(

                provider_df=provider_df,

                inpatient_df=inpatient_df,

                outpatient_df=outpatient_df,

                beneficiary_df=beneficiary_df

            )

        )


        # ----------------------------------------------------
        # 4. VERIFY 43 FEATURES
        # ----------------------------------------------------

        if X_input.shape[1] != 43:

            return jsonify({

                "status":
                    "error",

                "error": (

                    "Feature engineering did not "

                    "produce exactly 43 features."

                ),

                "feature_count":
                    X_input.shape[1]

            }), 500


        if list(X_input.columns) != feature_names:

            return jsonify({

                "status":
                    "error",

                "error": (

                    "Generated feature order does "

                    "not match trained model."

                )

            }), 500


        # ----------------------------------------------------
        # 5. MODEL PREDICTION
        # ----------------------------------------------------

        fraud_probabilities = (

            model.predict_proba(

                X_input

            )[:, 1]

        )


        predictions = (

            fraud_probabilities >= THRESHOLD

        ).astype(int)


        # ----------------------------------------------------
        # 6. BUILD RESULTS
        # ----------------------------------------------------

        results = []


        for i in range(len(X_input)):

            probability = float(

                fraud_probabilities[i]

            )


            prediction = (

                "Fraud"

                if predictions[i] == 1

                else "Not Fraud"

            )


            risk_level = get_risk_level(

                probability

            )


            provider_id = str(

                provider_features.iloc[i][
                    "Provider"
                ]

            )


            results.append({

                "Provider":
                    provider_id,

                "Fraud_Probability":
                    probability,

                "Risk_Score":
                    round(
                        probability * 100,
                        2
                    ),

                "Prediction":
                    prediction,

                "Risk_Level":
                    risk_level

            })


        # ----------------------------------------------------
        # 6A. GEOGRAPHIC ANALYTICS
        #
        # IMPORTANT:
        #
        # State and County are NOT added to the
        # 43 model features.
        #
        # They are used separately for dashboard
        # geographic analytics.
        #
        # Geography comes from the beneficiary and
        # is connected to providers through claims.
        # ----------------------------------------------------

        print(
            "\n========== GEOGRAPHIC ANALYTICS =========="
        )


        predictions_df = pd.DataFrame(

            results

        )


        geographic_analysis = (

            create_geographic_summary(

                beneficiary_df=
                    beneficiary_df,

                inpatient_df=
                    inpatient_df,

                outpatient_df=
                    outpatient_df,

                predictions_df=
                    predictions_df

            )

        )


        print(

            "States:",

            geographic_analysis[
                "metadata"
            ][
                "states_found"
            ]

        )


        print(

            "State/County combinations:",

            geographic_analysis[
                "metadata"
            ][
                "counties_found"
            ]

        )


        print(

            "Geographic coverage:",

            geographic_analysis[
                "metadata"
            ][
                "geographic_coverage_percentage"
            ],

            "%"

        )


        # ----------------------------------------------------
        # 7. TOP RISK PROVIDER INDEX
        # ----------------------------------------------------

        top_risk_index = int(

            np.argmax(

                fraud_probabilities

            )

        )


        # ----------------------------------------------------
        # 8. SHAP FOR TOP-RISK PROVIDER
        # ----------------------------------------------------

        top_reasons = (

            get_shap_explanation(

                X_input,

                top_risk_index,

                top_n=10

            )

        )


        # ----------------------------------------------------
        # 8A. SHAP FOR EVERY PROVIDER
        # ----------------------------------------------------

        provider_ids = [

            str(

                provider_features.iloc[i][
                    "Provider"
                ]

            )

            for i
            in range(len(X_input))

        ]


        explanations = (

            get_all_shap_explanations(

                X_input,

                provider_ids,

                top_n=10

            )

        )


        # ----------------------------------------------------
        # 9. SUMMARY
        # ----------------------------------------------------

        prediction_counts = {

            "Fraud": int(

                np.sum(

                    predictions == 1

                )

            ),

            "Not Fraud": int(

                np.sum(

                    predictions == 0

                )

            )

        }


        risk_counts = {

            "HIGH": int(

                sum(

                    get_risk_level(p)
                    == "HIGH"

                    for p
                    in fraud_probabilities

                )

            ),

            "MEDIUM": int(

                sum(

                    get_risk_level(p)
                    == "MEDIUM"

                    for p
                    in fraud_probabilities

                )

            ),

            "LOW": int(

                sum(

                    get_risk_level(p)
                    == "LOW"

                    for p
                    in fraud_probabilities

                )

            )

        }


        # ----------------------------------------------------
        # 10. RETURN RESPONSE
        # ----------------------------------------------------

        return jsonify({

            "status":
                "success",

            "mode":
                "full_analysis",

            "rows_processed":
                len(results),

            "feature_count":
                X_input.shape[1],

            "threshold":
                THRESHOLD,

            "prediction_summary":
                prediction_counts,

            "risk_summary":
                risk_counts,

            "top_risk_provider":
                results[
                    top_risk_index
                ],

            "top_risk_explanation":
                top_reasons,

            "explanations":
                explanations,

            "results":
                results,

            "geographic_analysis":
                geographic_analysis

        })


    except Exception as e:

        print(

            "Full analysis error:",

            str(e)

        )


        return jsonify({

            "status":
                "error",

            "error":
                "Full analysis failed.",

            "details":
                str(e)

        }), 500


# ============================================================
# MODE 2
# QUICK ANALYSIS
#
# Upload one CSV containing the 43 engineered features.
#
# Geographic analytics is NOT performed here because
# this endpoint receives only the 43 model features.
# ============================================================

@app.route(
    "/predict-csv",
    methods=["POST"]
)
def predict_csv():

    try:

        # ----------------------------------------------------
        # 1. CHECK FILE
        # ----------------------------------------------------

        if "file" not in request.files:

            return jsonify({

                "status":
                    "error",

                "error":
                    "No CSV file uploaded."

            }), 400


        file = request.files["file"]


        if file.filename == "":

            return jsonify({

                "status":
                    "error",

                "error":
                    "No file selected."

            }), 400


        # ----------------------------------------------------
        # 2. READ CSV
        # ----------------------------------------------------

        df = pd.read_csv(file)


        print(

            f"Received CSV with shape: "
            f"{df.shape}"

        )


        # ----------------------------------------------------
        # 3. CHECK REQUIRED FEATURES
        # ----------------------------------------------------

        missing_features = [

            feature

            for feature in feature_names

            if feature not in df.columns

        ]


        if missing_features:

            return jsonify({

                "status":
                    "error",

                "error":
                    "Missing required features.",

                "missing_features":
                    missing_features

            }), 400


        # ----------------------------------------------------
        # 4. SELECT EXACT 43 FEATURES
        # ----------------------------------------------------

        X_input = df[
            feature_names
        ].copy()


        # ----------------------------------------------------
        # 5. NUMERIC VALIDATION
        # ----------------------------------------------------

        non_numeric_columns = []


        for column in feature_names:

            if not pd.api.types.is_numeric_dtype(

                X_input[column]

            ):

                non_numeric_columns.append(

                    column

                )


        if non_numeric_columns:

            return jsonify({

                "status":
                    "error",

                "error":
                    "Non-numeric values found.",

                "columns":
                    non_numeric_columns

            }), 400


        # ----------------------------------------------------
        # 6. MISSING VALUE VALIDATION
        # ----------------------------------------------------

        missing_value_columns = (

            X_input.columns[

                X_input.isnull().any()

            ].tolist()

        )


        if missing_value_columns:

            return jsonify({

                "status":
                    "error",

                "error":
                    "Missing values found.",

                "columns":
                    missing_value_columns

            }), 400


        # ----------------------------------------------------
        # 7. PREDICTION
        # ----------------------------------------------------

        fraud_probabilities = (

            model.predict_proba(

                X_input

            )[:, 1]

        )


        predictions = (

            fraud_probabilities >= THRESHOLD

        ).astype(int)


        # ----------------------------------------------------
        # 8. RESULTS
        # ----------------------------------------------------

        results = []


        for i in range(len(X_input)):

            probability = float(

                fraud_probabilities[i]

            )


            prediction = (

                "Fraud"

                if predictions[i] == 1

                else "Not Fraud"

            )


            risk_level = get_risk_level(

                probability

            )


            result = {

                "Fraud_Probability":
                    probability,

                "Risk_Score":
                    round(
                        probability * 100,
                        2
                    ),

                "Prediction":
                    prediction,

                "Risk_Level":
                    risk_level

            }


            # Preserve Provider if supplied

            if "Provider" in df.columns:

                result[

                    "Provider"

                ] = str(

                    df.iloc[i][
                        "Provider"
                    ]

                )


            results.append(result)


        # ----------------------------------------------------
        # 9. TOP-RISK PROVIDER
        # ----------------------------------------------------

        top_risk_index = int(

            np.argmax(

                fraud_probabilities

            )

        )


        top_reasons = (

            get_shap_explanation(

                X_input,

                top_risk_index,

                top_n=10

            )

        )


        # ----------------------------------------------------
        # 9A. SHAP FOR EVERY PROVIDER
        # ----------------------------------------------------

        if "Provider" in df.columns:

            provider_ids = [

                str(

                    df.iloc[i][
                        "Provider"
                    ]

                )

                for i
                in range(len(X_input))

            ]


        else:

            provider_ids = [

                str(i)

                for i
                in range(len(X_input))

            ]


        explanations = (

            get_all_shap_explanations(

                X_input,

                provider_ids,

                top_n=10

            )

        )


        # ----------------------------------------------------
        # 10. SUMMARY
        # ----------------------------------------------------

        prediction_counts = {

            "Fraud": int(

                np.sum(

                    predictions == 1

                )

            ),

            "Not Fraud": int(

                np.sum(

                    predictions == 0

                )

            )

        }


        risk_counts = {

            "HIGH": int(

                sum(

                    get_risk_level(p)
                    == "HIGH"

                    for p
                    in fraud_probabilities

                )

            ),

            "MEDIUM": int(

                sum(

                    get_risk_level(p)
                    == "MEDIUM"

                    for p
                    in fraud_probabilities

                )

            ),

            "LOW": int(

                sum(

                    get_risk_level(p)
                    == "LOW"

                    for p
                    in fraud_probabilities

                )

            )

        }


        # ----------------------------------------------------
        # 11. RETURN
        # ----------------------------------------------------

        return jsonify({

            "status":
                "success",

            "mode":
                "quick_analysis",

            "rows_processed":
                len(results),

            "feature_count":
                X_input.shape[1],

            "threshold":
                THRESHOLD,

            "prediction_summary":
                prediction_counts,

            "risk_summary":
                risk_counts,

            "top_risk_result":
                results[
                    top_risk_index
                ],

            "top_risk_explanation":
                top_reasons,

            "explanations":
                explanations,

            "results":
                results

        })


    except Exception as e:

        print(

            "Quick prediction error:",

            str(e)

        )


        return jsonify({

            "status":
                "error",

            "error":
                "Prediction failed.",

            "details":
                str(e)

        }), 500


# ============================================================
# RUN FLASK
# ============================================================

if __name__ == "__main__":

    app.run(

        host="0.0.0.0",

        port=5000,

        debug=True

    )