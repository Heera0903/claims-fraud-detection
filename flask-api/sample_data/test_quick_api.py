import requests
import json

url = "http://127.0.0.1:5000/predict-csv"

# 43-feature CSV generated during our testing
file_path = "test_features.csv"

with open(file_path, "rb") as f:

    files = {
        "file": (
            "test_features.csv",
            f,
            "text/csv"
        )
    }

    print("Sending 43-feature CSV to /predict-csv...")

    response = requests.post(
        url,
        files=files
    )


print("\nHTTP Status:", response.status_code)

print("\n========== API RESPONSE ==========")

try:

    data = response.json()

    print(
        json.dumps(
            data,
            indent=2
        )
    )

except Exception:

    print(response.text)