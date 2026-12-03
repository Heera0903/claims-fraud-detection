import { useEffect, useState } from 'react';
import {
  Box,
  Typography,
  Card,
  CardContent,
  Grid,
  Alert,
  CircularProgress,
  Button,
  MenuItem,
  TextField,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow
} from '@mui/material';
import PictureAsPdfIcon from '@mui/icons-material/PictureAsPdf';
import TableViewIcon from '@mui/icons-material/TableView';
import RefreshIcon from '@mui/icons-material/Refresh';
import client, { apiError } from '../api/client';
import RiskBadge from '../components/RiskBadge';
import StatCard from '../components/StatCard';

export default function ReportsPage() {
  const [analyses, setAnalyses] = useState([]);
  const [selected, setSelected] = useState('');
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    client
      .get('/analysis')
      .then((res) => {
        const list = res.data || [];
        setAnalyses(list);
        if (list.length > 0) {
          setSelected(list[0].analysisId);
        }
      })
      .catch((err) => setError(apiError(err)));
  }, []);

  useEffect(() => {
    if (!selected) return;
    setLoading(true);
    setError('');
    client
      .get(`/reports/${selected}`)
      .then((res) => setReport(res.data))
      .catch((err) => setError(apiError(err)))
      .finally(() => setLoading(false));
  }, [selected]);

  const download = (kind) => {
    const token = localStorage.getItem('token');
    const url = `http://localhost:8080/api/reports/${selected}/${kind}`;
    fetch(url, { headers: { Authorization: `Bearer ${token}` } })
      .then((res) => res.blob())
      .then((blob) => {
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob);
        a.download = kind === 'pdf' ? `report-${selected}.pdf` : `report-${selected}.csv`;
        a.click();
        URL.revokeObjectURL(a.href);
      })
      .catch((err) => setError(err.message));
  };

  if (analyses.length === 0 && !loading && !error) {
    return (
      <Box>
        <Typography variant="h5" gutterBottom>Reports</Typography>
        <Card><CardContent><Typography color="text.secondary">No completed analyses to report on.</Typography></CardContent></Card>
      </Box>
    );
  }

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Reports
      </Typography>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 4 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Select Analysis
              </Typography>
              <TextField
                select
                fullWidth
                value={selected}
                onChange={(e) => setSelected(e.target.value)}
                size="small"
                disabled={loading}
              >
                {analyses.map((a) => (
                  <MenuItem key={a.analysisId} value={a.analysisId}>
                    {a.analysisId} ({a.mode}) — {a.status}
                  </MenuItem>
                ))}
              </TextField>

              <Box sx={{ mt: 3, display: 'flex', gap: 1.5 }}>
                <Button
                  variant="contained"
                  startIcon={<PictureAsPdfIcon />}
                  onClick={() => download('pdf')}
                  disabled={!selected}
                >
                  Download PDF
                </Button>
                <Button
                  variant="outlined"
                  startIcon={<TableViewIcon />}
                  onClick={() => download('csv')}
                  disabled={!selected}
                >
                  Download CSV
                </Button>
              </Box>
              <Button
                startIcon={<RefreshIcon />}
                size="small"
                sx={{ mt: 2 }}
                onClick={() => {
                  const a = selected;
                  setLoading(true);
                  client.get(`/reports/${a}`).then((res) => setReport(res.data)).catch((err) => setError(apiError(err))).finally(() => setLoading(false));
                }}
              >
                Refresh
              </Button>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 8 }}>
          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
          {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}><CircularProgress /></Box>}
          {report && !loading && (
            <Box>
              <Grid container spacing={2} sx={{ mb: 2 }}>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <StatCard title="Total Claims" value={report.totalClaims.toLocaleString()} />
                </Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <StatCard title="Total Reimbursement" value={`$${(report.totalReimbursement / 1e6).toFixed(2)}M`} />
                </Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <StatCard title="Avg / Claim" value={`$${report.averageReimbursementPerClaim.toFixed(2)}`} />
                </Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <StatCard title="High-Risk Providers" value={report.highRiskProviders.length} />
                </Grid>
              </Grid>

              <Card sx={{ mb: 2 }}>
                <CardContent>
                  <Typography variant="h6" gutterBottom>
                    Top Risk Provider
                  </Typography>
                  <Table size="small">
                    <TableBody>
                      <TableRow>
                        <TableCell>Provider</TableCell>
                        <TableCell>{report.topRiskProvider.providerId}</TableCell>
                      </TableRow>
                      <TableRow>
                        <TableCell>Risk Score</TableCell>
                        <TableCell>{report.topRiskProvider.riskScore.toFixed(2)}</TableCell>
                      </TableRow>
                      <TableRow>
                        <TableCell>Prediction</TableCell>
                        <TableCell>{report.topRiskProvider.prediction}</TableCell>
                      </TableRow>
                      <TableRow>
                        <TableCell>Risk Level</TableCell>
                        <TableCell><RiskBadge level={report.topRiskProvider.riskLevel} /></TableCell>
                      </TableRow>
                    </TableBody>
                  </Table>
                </CardContent>
              </Card>

              <Card sx={{ mb: 2 }}>
                <CardContent>
                  <Typography variant="h6" gutterBottom>
                    Top Contributing Factors (SHAP)
                  </Typography>
                  <TableContainer>
                    <Table size="small">
                      <TableHead>
                        <TableRow>
                          <TableCell>Feature</TableCell>
                          <TableCell align="right">Feature Value</TableCell>
                          <TableCell align="right">SHAP Value</TableCell>
                          <TableCell>Impact</TableCell>
                        </TableRow>
                      </TableHead>
                      <TableBody>
                        {(report.topRiskExplanation || []).map((f, i) => (
                          <TableRow key={i}>
                            <TableCell>{f.Feature}</TableCell>
                            <TableCell align="right">{f.Feature_Value}</TableCell>
                            <TableCell align="right">{f.SHAP_Value.toFixed(4)}</TableCell>
                            <TableCell>{f.Impact}</TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </TableContainer>
                </CardContent>
              </Card>

              <Card>
                <CardContent>
                  <Typography variant="h6" gutterBottom>
                    High-Risk Provider List
                  </Typography>
                  <TableContainer sx={{ maxHeight: 360 }}>
                    <Table size="small" stickyHeader>
                      <TableHead>
                        <TableRow>
                          <TableCell>Provider</TableCell>
                          <TableCell align="right">Risk Score</TableCell>
                          <TableCell>Risk Level</TableCell>
                        </TableRow>
                      </TableHead>
                      <TableBody>
                        {(report.highRiskProviders || []).map((p) => (
                          <TableRow key={p.providerId} hover>
                            <TableCell>{p.providerId}</TableCell>
                            <TableCell align="right">{p.riskScore.toFixed(2)}</TableCell>
                            <TableCell><RiskBadge level={p.riskLevel} /></TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </TableContainer>
                </CardContent>
              </Card>
            </Box>
          )}
        </Grid>
      </Grid>
    </Box>
  );
}
