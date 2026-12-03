import requests


url = "http://127.0.0.1:5000/analyze"


files = {
    "provider": open(
        "Test-1542969243754.csv",
        "rb"
    ),

    "beneficiary": open(
        "Test_Beneficiarydata-1542969243754.csv",
        "rb"
    ),

    "inpatient": open(
        "Test_Inpatientdata-1542969243754.csv",
        "rb"
    ),

    "outpatient": open(
        "Test_Outpatientdata-1542969243754.csv",
        "rb"
    )
}


try:

    print("Sending 4 test CSVs to Flask...")


    response = requests.post(
        url,
        files=files,
        timeout=300
    )


    print(
        "\nHTTP Status:",
        response.status_code
    )


    # ========================================================
    # SUCCESS
    # ========================================================

    if response.status_code == 200:

        data = response.json()


        print(
            "\n========== API SUCCESS =========="
        )


        print(
            "Rows processed:",
            data.get("rows_processed")
        )


        print(
            "Feature count:",
            data.get("feature_count")
        )


        print(
            "Threshold:",
            data.get("threshold")
        )


        print(
            "Risk summary:",
            data.get("risk_summary")
        )


        print(
            "\nTop risk provider:"
        )


        print(
            data.get("top_risk_provider")
        )


        # ====================================================
        # GEOGRAPHIC ANALYTICS
        # ====================================================

        geographic = data.get(
            "geographic_analysis"
        )


        if geographic:

            print(
                "\n========== GEOGRAPHIC ANALYTICS =========="
            )


            # ------------------------------------------------
            # Metadata
            # ------------------------------------------------

            metadata = geographic.get(
                "metadata",
                {}
            )


            print(
                "\nMetadata:"
            )


            for key, value in metadata.items():

                print(
                    f"{key}: {value}"
                )


            # ------------------------------------------------
            # State records
            # ------------------------------------------------

            state_data = geographic.get(
                "by_state",
                []
            )


            print(
                "\nNumber of state records:",
                len(state_data)
            )


            # ------------------------------------------------
            # County records
            # ------------------------------------------------

            county_data = geographic.get(
                "by_county",
                []
            )


            print(
                "Number of county records:",
                len(county_data)
            )


            # ------------------------------------------------
            # Success message
            # ------------------------------------------------

            print(
                "\n✓ Geographic Analytics is connected!"
            )


        else:

            print(
                "\n❌ Geographic Analytics is NOT "
                "present in API response."
            )


    # ========================================================
    # API ERROR
    # ========================================================

    else:

        print(
            "\n❌ API Error:"
        )


        print(
            response.text
        )


finally:

    # ========================================================
    # CLOSE FILES
    # ========================================================

    for file in files.values():

        file.close()