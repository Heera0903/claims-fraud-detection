import { useEffect, useMemo, useState } from 'react';
import { useParams, Link as RouterLink } from 'react-router-dom';
import {
  Box,
  Typography,
  Card,
  CardContent,
  Grid,
  Alert,
  CircularProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TablePagination,
  Chip
} from '@mui/material';
import { ResponsiveContainer, PieChart, Pie, Cell, Tooltip, BarChart, Bar, XAxis, YAxis, CartesianGrid, Legend } from 'recharts';
import client from '../api/client';
import RiskBadge from '../components/RiskBadge';
import StatCard from '../components/StatCard';

const COLORS = { Fraud: '#d32f2f', 'Not Fraud': '#2e7d32', HIGH: '#d32f2f', MEDIUM: '#ed6c02', LOW: '#2e7d32' };

export default function AnalysisDetailPage() {
  const { analysisId } = useParams();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [riskFilter, setRiskFilter] = useState('');

  useEffect(() => {
    client
      .get(`/analysis/${analysisId}`)
      .then((res) => setData(res.data))
      .catch((err) => setError(err.response?.data?.message || err.message));
  }, [analysisId]);

  const filtered = useMemo(() => {
    if (!data) return [];
    const rows = data.results || [];
    if (!riskFilter) return rows;
    return rows.filter((r) => r.riskLevel === riskFilter);
  }, [data, riskFilter]);

  const pageRows = filtered.slice(page * size, page * size + size);

  if (error) return <Alert severity="error">{error}</Alert>;
  if (!data) return <Box sx={{ display: 'flex', justifyContent: 'center', py: 10 }}><CircularProgress /></Box>;

  const s = data.summary;
  const predictionData = Object.entries(data.predictionSummary || {}).map(([name, value]) => ({ name, value }));
  const riskData = Object.entries(data.riskSummary || {}).map(([name, value]) => ({ name, value }));
  const xaiData = (data.topRiskExplanation || []).map((f) => ({ feature: f.Feature, value: f.SHAP_Value }));

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Analysis {analysisId}
      </Typography>

      {s.status !== 'COMPLETED' ? (
        <Alert severity={s.status === 'FAILED' ? 'error' : 'info'} sx={{ mb: 2 }}>
          Status: {s.status}{s.errorMessage ? ` — ${s.errorMessage}` : ''}
        </Alert>
      ) : (
        <>
          <Grid container spacing={2} sx={{ mb: 2 }}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard title="Providers" value={s.rowsProcessed} sub={`${s.featureCount} features`} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard title="Fraud / Not Fraud" value={`${s.fraudCount} / ${s.notFraudCount}`} color="#d32f2f" />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard title="High Risk" value={s.highRiskCount} color="#d32f2f" />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <StatCard title="Top Provider" value={s.topRiskProviderId} />
            </Grid>
          </Grid>

          <Grid container spacing={2} sx={{ mb: 2 }}>
            <Grid size={{ xs: 12, md: 4 }}>
              <Card><CardContent>
                <Typography variant="h6" gutterBottom>Prediction Summary</Typography>
                <ResponsiveContainer width="100%" height={220}>
                  <PieChart>
                    <Pie data={predictionData} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={80} label>
                      {predictionData.map((e) => <Cell key={e.name} fill={COLORS[e.name]} />)}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </CardContent></Card>
            </Grid>
            <Grid size={{ xs: 12, md: 4 }}>
              <Card><CardContent>
                <Typography variant="h6" gutterBottom>Risk Levels</Typography>
                <ResponsiveContainer width="100%" height={220}>
                  <BarChart data={riskData}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="name" />
                    <YAxis />
                    <Tooltip />
                    <Bar dataKey="value" name="Providers">
                      {riskData.map((e) => <Cell key={e.name} fill={COLORS[e.name]} />)}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </CardContent></Card>
            </Grid>
            <Grid size={{ xs: 12, md: 4 }}>
              <Card><CardContent>
                <Typography variant="h6" gutterBottom>Top Risk Factors (SHAP)</Typography>
                <ResponsiveContainer width="100%" height={220}>
                  <BarChart data={xaiData} layout="vertical">
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis type="number" />
                    <YAxis type="category" dataKey="feature" width={120} />
                    <Tooltip />
                    <Bar dataKey="value" name="SHAP" fill="#1a56db" />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent></Card>
            </Grid>
          </Grid>

          <Card sx={{ mb: 2 }}>
            <CardContent>
              <Box display="flex" alignItems="center" justifyContent="space-between" mb={1}>
                <Typography variant="h6">Provider Results</Typography>
                <Box sx={{ display: 'flex', gap: 1 }}>
                  {['', 'HIGH', 'MEDIUM', 'LOW'].map((lvl) => (
                    <Chip
                      key={lvl}
                      size="small"
                      label={lvl || 'All'}
                      color={riskFilter === lvl ? 'primary' : 'default'}
                      variant={riskFilter === lvl ? 'filled' : 'outlined'}
                      onClick={() => { setRiskFilter(lvl); setPage(0); }}
                    />
                  ))}
                </Box>
              </Box>
              <TableContainer>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Provider</TableCell>
                      <TableCell align="right">Risk Score</TableCell>
                      <TableCell align="right">Probability</TableCell>
                      <TableCell>Prediction</TableCell>
                      <TableCell>Level</TableCell>
                      <TableCell>Actions</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {pageRows.map((r) => (
                      <TableRow key={r.providerId} hover>
                        <TableCell>{r.providerId}</TableCell>
                        <TableCell align="right">{r.riskScore.toFixed(2)}</TableCell>
                        <TableCell align="right">{r.fraudProbability.toFixed(4)}</TableCell>
                        <TableCell>{r.prediction}</TableCell>
                        <TableCell><RiskBadge level={r.riskLevel} /></TableCell>
                        <TableCell><RouterLink to={`/providers/${r.providerId}`}>Details</RouterLink></TableCell>
                      </TableRow>
                    ))}
                    {pageRows.length === 0 && (
                      <TableRow><TableCell colSpan={6} align="center">No results.</TableCell></TableRow>
                    )}
                  </TableBody>
                </Table>
              </TableContainer>
              <TablePagination
                component="div"
                count={filtered.length}
                page={page}
                rowsPerPage={size}
                onPageChange={(_, p) => setPage(p)}
                onRowsPerPageChange={(e) => { setSize(parseInt(e.target.value, 10)); setPage(0); }}
                rowsPerPageOptions={[10, 25, 50, 100]}
              />
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Geographic Summary
              </Typography>
              <Grid container spacing={2}>
                <Grid size={{ xs: 6, md: 3 }}>
                  <StatCard title="States" value={data.geographicStates.length} />
                </Grid>
                <Grid size={{ xs: 6, md: 3 }}>
                  <StatCard title="Counties" value={data.geographicCounties.length} />
                </Grid>
                <Grid size={{ xs: 12, md: 6 }}>
                  <Box display="flex" alignItems="center" justifyContent="space-between" sx={{ height: '100%' }}>
                    <Typography variant="body2" color="text.secondary">
                      Geographic metadata: {data.geographicMetadata ? JSON.stringify(data.geographicMetadata) : 'n/a'}
                    </Typography>
                    <RouterLink to="/geographic">Open Geographic Analytics</RouterLink>
                  </Box>
                </Grid>
              </Grid>
            </CardContent>
          </Card>
        </>
      )}
    </Box>
  );
}
