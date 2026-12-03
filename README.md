# Healthcare Claims Fraud Detection & Provider Risk Scoring

Full-stack application that detects fraudulent healthcare claims and produces provider risk scores.

- **Backend**: Spring Boot 3.3.4 (Java 17), Spring Security (JWT), Spring Data JPA, MySQL 8, OpenPDF, commons-csv.
- **ML Engine**: An existing Python/Flask service (`flask-api/`) running an XGBoost model + SHAP explainer with 43 engineered features. It is consumed as-is and is **never rewritten**.
- **Frontend**: React 19 + Vite 7 + MUI 7 + Recharts 3 + React Router 7 + Axios.

```
Browser (React :5173)
   └── REST/JWT ──> Spring Boot (:8080) ── multipart/JSON ──> Flask ML API (:5000)
        └── MySQL 8 (:3306)
```

The Spring Boot backend is the only component that talks to Flask and to MySQL. The frontend only talks to Spring Boot.

## Architecture / Flow

### Full Analysis (`POST /api/analysis/full`)
1. User uploads 4 CSV files (provider, beneficiary, inpatient, outpatient).
2. Backend creates an `analysis_runs` row (`PENDING`), then forwards the files to Flask `POST /analyze`.
3. Flask performs feature engineering over 135K+ claims, runs XGBoost + SHAP, and computes beneficiary-geography aggregates.
4. Backend maps the response into `analysis_runs`, `provider_risk_results`, `shap_factors`, `geographic_state_summary`, `geographic_county_summary`.
5. Status is set to `COMPLETED` (or `FAILED`; failed runs are persisted too).

### Quick Analysis (`POST /api/analysis/quick`)
1. User uploads one feature file (the 43 pre-engineered features).
2. Backend forwards it to Flask `POST /predict-csv`.
3. Same result pipeline (no geographic data).

### Scoring rules (values always come from Flask)
- Risk Score = Fraud Probability × 100
- LOW = 0–49.99, MEDIUM = 50–74.99, HIGH = 75–100, fraud threshold = 0.50
- State/County = beneficiary geography of claims (never provider location)
- SHAP factors stored for the top-risk provider of each run

### Roles
| Role | Access |
| --- | --- |
| ADMIN | Everything incl. `/api/users/**` CRUD |
| MANAGER | All analytics/reports |
| INVESTIGATOR | Analyses, providers, dashboards, reports |

Seeded accounts: `admin/admin123`, `manager/manager123`, `investigator/investigator123`.

## Prerequisites
- JDK 17+ (tested with 23, compiled for 17)
- Node.js 20.19+ / npm
- MySQL 8 running on `localhost:3306` (database `claims_fraud_detection` is created automatically)
- Python 3.11+ with `flask`, `pandas`, `joblib` (for the ML API)

## 1. ML API (Flask) — port 5000

```powershell
cd flask-api
$env:PYTHONIOENCODING="utf-8"
python app.py
```

Verify: `GET http://127.0.0.1:5000/health` → model + explainer + 43 features loaded.

## 2. Backend (Spring Boot) — port 8080

Config is in `backend/src/main/resources/application.properties` and can be overridden with env vars:
`DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `FLASK_BASE_URL`.

```powershell
cd backend
.\mvnw.cmd -DskipTests package
java -jar target\detection-0.0.1-SNAPSHOT.jar
```

Verify: `GET http://localhost:8080/api/health` → `UP`, database `CONNECTED`, mlService `CONNECTED`.

## 3. Frontend (React) — port 5173

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and sign in (e.g. `investigator/investigator123`).

## API Surface (all under `/api`, Bearer JWT)

| Endpoint | Method | Notes |
| --- | --- | --- |
| `/auth/login` | POST | `{username, password}` → JWT + user |
| `/health` | GET | Status of app, DB, ML service |
| `/dashboard/summary` | GET | KPIs for latest completed run |
| `/analysis` | GET | Run history |
| `/analysis/{analysisId}` | GET | Full detail (summary, results, SHAP, geography) |
| `/analysis/full` | POST | Multipart `provider`, `beneficiary`, `inpatient`, `outpatient` |
| `/analysis/quick` | POST | Multipart `file` |
| `/providers?page&size&search&riskLevel&sort` | GET | Paged provider results |
| `/providers/{providerId}` | GET | Detail + SHAP factors |
| `/geographic/state` | GET | `{analysisId, metadata, states, counties}` |
| `/geographic/county` | GET | Same wrapper shape |
| `/reports/{analysisId}` | GET | JSON report |
| `/reports/{analysisId}/pdf` | GET | OpenPDF report |
| `/reports/{analysisId}/csv` | GET | commons-csv provider export |
| `/users` | GET/POST | Admin only |
| `/users/{id}` | PUT/DELETE | Admin only |

## Sample Data
`flask-api/sample_data/` contains the raw claims CSVs (`Test-*.csv`) and a pre-built `test_features.csv` for quick mode. They are used by the demo test scripts there.

## Layout
```
backend/     Spring Boot application
flask-api/   Flask ML service (copied, do not modify)
frontend/    React application
```

## Notes / Troubleshooting
- If MySQL auth fails, set `DB_USERNAME`/`DB_PASSWORD` env vars before launching the jar.
- If the ML service is down, analyses return `502` (`FlaskUnavailableException`) with a clear JSON error.
- If the DB was previously managed by the older project, drop `claims_fraud_detection` once so Hibernate recreates the current schema cleanly.
