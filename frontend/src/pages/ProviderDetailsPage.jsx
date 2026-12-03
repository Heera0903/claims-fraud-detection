import { useEffect, useState } from 'react';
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
  TableRow
} from '@mui/material';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Cell } from 'recharts';
import client from '../api/client';
import RiskBadge from '../components/RiskBadge';
import StatCard from '../components/StatCard';

export default function ProviderDetailsPage() {
  const { providerId } = useParams();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    client
      .get(`/providers/${providerId}`)
      .then((res) => setData(res.data))
      .catch((err) => setError(err.response?.data?.message || err.message));
  }, [providerId]);

  if (error) return <Alert severity="error">{error}</Alert>;
  if (!data) return <Box sx={{ display: 'flex', justifyContent: 'center', py: 10 }}><CircularProgress /></Box>;

  const shapData = (data.shapFactors || []).map((f) => ({
    feature: f.Feature,
    featureValue: f.Feature_Value,
    value: f.SHAP_Value,
    impact: f.Impact
  }));

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Provider {data.providerId}
      </Typography>

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="Risk Score" value={data.riskScore.toFixed(2)} />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <Card><CardContent><Typography variant="body2" color="text.secondary">Risk Level</Typography>
            <RiskBadge level={data.riskLevel} /></CardContent></Card>
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="Fraud Probability" value={data.fraudProbability.toFixed(4)} />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="Prediction" value={data.prediction} />
        </Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 5 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Explainable AI — Top Contributing Factors
              </Typography>
              {shapData.length === 0 ? (
                <Typography variant="body2" color="text.secondary">
                  No SHAP data — SHAP explanations are generated only for the highest-risk provider of an analysis run.
                </Typography>
              ) : (
                <ResponsiveContainer width="100%" height={320}>
                  <BarChart data={shapData} layout="vertical">
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis type="number" />
                    <YAxis type="category" dataKey="feature" width={170} />
                    <Tooltip />
                    <Bar dataKey="value" name="SHAP value">
                      {shapData.map((f, i) => (
                        <Cell key={i} fill={f.value >= 0 ? '#d32f2f' : '#2e7d32'} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              )}
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, md: 7 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                SHAP Factor Details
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
                    {shapData.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4} align="center">
                          SHAP factors are only computed for the highest-risk provider of each analysis run.
                        </TableCell>
                      </TableRow>
                    ) : (
                      shapData.map((f, i) => (
                        <TableRow key={i}>
                          <TableCell>{f.feature}</TableCell>
                          <TableCell align="right">
                            {typeof f.featureValue === 'number' ? f.featureValue.toFixed(4) : f.featureValue}
                          </TableCell>
                          <TableCell align="right">{(f.value || 0).toFixed(4)}</TableCell>
                          <TableCell>{f.impact}</TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </TableContainer>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
        Analysis: <RouterLink to={`/analysis/${data.analysisId}`}>{data.analysisId}</RouterLink> ({data.mode})
      </Typography>
    </Box>
  );
}
