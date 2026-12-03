import { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  Typography,
  Card,
  CardContent,
  Tabs,
  Tab,
  Button,
  Alert,
  LinearProgress,
  Grid,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  CircularProgress,
  Divider
} from '@mui/material';
import UploadFileIcon from '@mui/icons-material/UploadFile';
import client, { apiError } from '../api/client';
import RiskBadge from '../components/RiskBadge';

function FileField({ label, file, onChange, required, hint, accept = '.csv,.xlsx,.xls,text/csv' }) {
  return (
    <Box sx={{ mb: 2 }}>
      <Button
        variant="outlined"
        component="label"
        startIcon={<UploadFileIcon />}
        sx={{ width: '100%', justifyContent: 'flex-start', py: 1.5 }}
        color={file ? 'success' : 'primary'}
      >
        {file ? file.name : `Select ${label}`}
        <input
          type="file"
          hidden
          accept={accept}
          required={required}
          onChange={(e) => onChange(e.target.files[0])}
        />
      </Button>
      {hint && (
        <Typography variant="caption" color="text.secondary">
          {hint}
        </Typography>
      )}
    </Box>
  );
}

function ResultSummary({ result }) {
  const s = result.summary;
  return (
    <Box sx={{ mt: 3 }}>
      <Alert severity="success" sx={{ mb: 2 }}>
        Analysis <strong>{s.analysisId}</strong> completed successfully — {s.rowsProcessed} providers,
        {s.featureCount} features, threshold {s.threshold}.
      </Alert>
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card><CardContent><Typography variant="body2" color="text.secondary">Fraud</Typography>
            <Typography variant="h6">{s.fraudCount}</Typography></CardContent></Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card><CardContent><Typography variant="body2" color="text.secondary">Not Fraud</Typography>
            <Typography variant="h6">{s.notFraudCount}</Typography></CardContent></Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card><CardContent><Typography variant="body2" color="text.secondary">High Risk</Typography>
            <Typography variant="h6">{s.highRiskCount}</Typography></CardContent></Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card><CardContent><Typography variant="body2" color="text.secondary">Top Provider</Typography>
            <Typography variant="h6">{s.topRiskProviderId}</Typography></CardContent></Card>
        </Grid>
      </Grid>
      <Card sx={{ mt: 2 }}>
        <CardContent>
          <Typography variant="h6" gutterBottom>
            Highest-Risk Provider
          </Typography>
          <TableContainer>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Provider</TableCell>
                  <TableCell align="right">Risk Score</TableCell>
                  <TableCell align="right">Probability</TableCell>
                  <TableCell>Prediction</TableCell>
                  <TableCell>Level</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                <TableRow>
                  <TableCell>{result.topRiskProvider.providerId}</TableCell>
                  <TableCell align="right">{result.topRiskProvider.riskScore.toFixed(2)}</TableCell>
                  <TableCell align="right">{result.topRiskProvider.fraudProbability.toFixed(4)}</TableCell>
                  <TableCell>{result.topRiskProvider.prediction}</TableCell>
                  <TableCell><RiskBadge level={result.topRiskProvider.riskLevel} /></TableCell>
                </TableRow>
              </TableBody>
            </Table>
          </TableContainer>
        </CardContent>
      </Card>
    </Box>
  );
}

export default function FraudAnalysisPage() {
  const [tab, setTab] = useState(0);
  const [files, setFiles] = useState({ provider: null, beneficiary: null, inpatient: null, outpatient: null });
  const [bundle, setBundle] = useState({ zip: null, workbook: null });
  const [quickFile, setQuickFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState('');
  const [result, setResult] = useState(null);
  const formRef = useRef();
  const navigate = useNavigate();

  const setFile = (key) => (f) => setFiles((prev) => ({ ...prev, [key]: f }));

  const handleFull = async (e) => {
    e.preventDefault();
    setError('');
    setResult(null);
    setLoading(true);
    setProgress(5);
    const fd = new FormData();
    if (bundle.zip) {
      fd.append('zip', bundle.zip);
    } else if (bundle.workbook) {
      fd.append('workbook', bundle.workbook);
    } else {
      fd.append('provider', files.provider);
      fd.append('beneficiary', files.beneficiary);
      fd.append('inpatient', files.inpatient);
      fd.append('outpatient', files.outpatient);
    }
    try {
      const { data } = await client.post('/analysis/full', fd, {
        onUploadProgress: (ev) => setProgress(Math.round((ev.loaded / ev.total) * 100))
      });
      setResult(data);
      setProgress(100);
    } catch (err) {
      setError(apiError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleQuick = async (e) => {
    e.preventDefault();
    setError('');
    setResult(null);
    setLoading(true);
    setProgress(5);
    const fd = new FormData();
    fd.append('file', quickFile);
    try {
      const { data } = await client.post('/analysis/quick', fd, {
        onUploadProgress: (ev) => setProgress(Math.round((ev.loaded / ev.total) * 100))
      });
      setResult(data);
      setProgress(100);
    } catch (err) {
      setError(apiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Fraud Analysis
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Run machine-learning fraud detection against providers. Full mode performs feature engineering on raw
        claims data; Quick mode scores providers from a pre-built feature file.
      </Typography>

      <Card>
        <CardContent>
          <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 3 }}>
            <Tab label="Full Analysis (Raw Claims)" />
            <Tab label="Quick Analysis (Feature File)" />
          </Tabs>

          {tab === 0 && (
            <Box component="form" ref={formRef} onSubmit={handleFull}>
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, md: 6 }}>
                  <FileField label="Provider File" file={files.provider} onChange={setFile('provider')} accept=".csv,.xlsx,.xls,.zip" hint="CSV, Excel or ZIP - e.g. Test-1542969243754.csv" />
                  <FileField label="Beneficiary File" file={files.beneficiary} onChange={setFile('beneficiary')} accept=".csv,.xlsx,.xls,.zip" hint="CSV, Excel or ZIP - e.g. Test_Beneficiarydata-*.csv" />
                </Grid>
                <Grid size={{ xs: 12, md: 6 }}>
                  <FileField label="Inpatient File" file={files.inpatient} onChange={setFile('inpatient')} accept=".csv,.xlsx,.xls,.zip" hint="CSV, Excel or ZIP - e.g. Test_Inpatientdata-*.csv" />
                  <FileField label="Outpatient File" file={files.outpatient} onChange={setFile('outpatient')} accept=".csv,.xlsx,.xls,.zip" hint="CSV, Excel or ZIP - e.g. Test_Outpatientdata-*.csv" />
                </Grid>
              </Grid>

              <Divider sx={{ my: 2 }}>or upload a single file</Divider>

              <Box>
                <Typography variant="subtitle2" gutterBottom>
                  One ZIP (containing the 4 datasets) or one Excel workbook (4 sheets) replaces the files above.
                </Typography>
                <FileField
                  label="ZIP archive (all 4 datasets)"
                  file={bundle.zip}
                  onChange={(f) => setBundle({ zip: f, workbook: null })}
                  accept=".zip,application/zip,application/x-zip-compressed"
                  hint="e.g. claims_data.zip - CSV or Excel files named by dataset inside"
                />
                <FileField
                  label="Excel workbook (4 sheets)"
                  file={bundle.workbook}
                  onChange={(f) => setBundle({ zip: null, workbook: f })}
                  accept=".xlsx,.xls"
                  hint="One .xlsx with sheets named Provider, Beneficiary, Inpatient, Outpatient"
                />
              </Box>

              <Button type="submit" variant="contained" size="large" disabled={loading} sx={{ mt: 1 }}>
                {loading ? <CircularProgress size={22} color="inherit" /> : 'Run Full Analysis'}
              </Button>
            </Box>
          )}

          {tab === 1 && (
            <Box component="form" onSubmit={handleQuick}>
              <FileField
                label="Feature File (43 features)"
                file={quickFile}
                onChange={setQuickFile}
                accept=".csv,.xlsx,.xls,.zip"
                hint="e.g. test_features.csv - CSV, Excel, or a ZIP containing one feature file"
              />
              <Button type="submit" variant="contained" size="large" disabled={loading} sx={{ mt: 1 }}>
                {loading ? <CircularProgress size={22} color="inherit" /> : 'Run Quick Analysis'}
              </Button>
            </Box>
          )}

          {loading && (
            <Box sx={{ mt: 3 }}>
              <LinearProgress variant="determinate" value={progress} />
              <Typography variant="caption" color="text.secondary" sx={{ mt: 1 }}>
                {progress < 100
                  ? `Uploading (${progress}%) — analysis continues on the server after upload...`
                  : 'Analyzing claims with the ML engine...'}
              </Typography>
            </Box>
          )}

          {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

          {result && (
            <Box>
              <ResultSummary result={result} />
              <Button variant="outlined" sx={{ mt: 2 }} onClick={() => navigate(`/analysis/${result.summary.analysisId}`)}>
                View Full Results
              </Button>
            </Box>
          )}
        </CardContent>
      </Card>
    </Box>
  );
}
