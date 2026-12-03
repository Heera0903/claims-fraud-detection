import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  Grid,
  Card,
  CardContent,
  Typography,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Box,
  CircularProgress,
  Button,
  Chip
} from '@mui/material';
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip as ReTooltip,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Legend,
  Label
} from 'recharts';
import PeopleIcon from '@mui/icons-material/People';
import WarningIcon from '@mui/icons-material/Warning';
import AttachMoneyIcon from '@mui/icons-material/AttachMoney';
import ShieldIcon from '@mui/icons-material/Shield';
import InfoOutlinedIcon from '@mui/icons-material/InfoOutlined';
import OpenInNewIcon from '@mui/icons-material/OpenInNew';
import client from '../api/client';
import StatCard from '../components/StatCard';
import RiskBadge from '../components/RiskBadge';

const COLORS = {
  Fraud: '#EF4444',
  'Not Fraud': '#10B981',
  HIGH: '#EF4444',
  MEDIUM: '#F59E0B',
  LOW: '#3B82F6'
};

const PIE_COLORS = ['#10B981', '#EF4444'];

function RiskBarTooltip({ active, payload, label }) {
  if (!active || !payload || !payload.length) return null;
  const total = payload[0].payload.total || 1;
  const pct = ((payload[0].value / total) * 100).toFixed(1);
  return (
    <Box sx={{
      bgcolor: 'var(--tooltip-bg)', color: 'var(--text-primary)', px: 1.5, py: 1, borderRadius: '8px',
      fontSize: '0.75rem', lineHeight: 1.5,
      border: '1px solid var(--tooltip-border)',
      boxShadow: '0 8px 24px rgba(0,0,0,0.15)'
    }}>
      <Typography sx={{ fontWeight: 600, fontSize: '0.75rem', color: 'var(--text-primary)' }}>{label}</Typography>
      <Typography sx={{ fontSize: '0.75rem', color: 'var(--chart-label)' }}>
        {payload[0].value.toLocaleString()} providers ({pct}%)
      </Typography>
    </Box>
  );
}

function PredictionTooltip({ active, payload }) {
  if (!active || !payload || !payload.length) return null;
  return (
    <Box sx={{
      bgcolor: 'var(--tooltip-bg)', color: 'var(--text-primary)', px: 1.5, py: 1, borderRadius: '8px',
      fontSize: '0.75rem',
      border: '1px solid var(--tooltip-border)',
      boxShadow: '0 8px 24px rgba(0,0,0,0.15)'
    }}>
      <Typography sx={{ fontWeight: 600, fontSize: '0.75rem', color: 'var(--text-primary)' }}>
        {payload[0].name}: {payload[0].value.toLocaleString()}
      </Typography>
    </Box>
  );
}

const CustomBarLabel = ({ x, y, width, value }) => {
  if (!value) return null;
  return (
    <text
      x={x + width / 2}
      y={y - 8}
      fill="var(--text-primary)"
      textAnchor="middle"
      fontSize={12}
      fontWeight={700}
      fontFamily="Inter, sans-serif"
    >
      {Number(value).toLocaleString()}
    </text>
  );
};

export default function DashboardPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    client
      .get('/dashboard/summary')
      .then((res) => setData(res.data))
      .catch((err) => setError(err.response?.data?.message || err.message));
  }, []);

  if (error) {
    return (
      <Box sx={{ py: 4 }}>
        <Box sx={{
          display: 'flex', alignItems: 'center', gap: 2, p: 2,
          bgcolor: 'rgba(239, 68, 68, 0.06)', border: '1px solid rgba(239, 68, 68, 0.15)',
          borderRadius: 2, color: 'var(--text-secondary)'
        }}>
          <Typography sx={{ flex: 1, fontSize: '0.875rem' }}>{error}</Typography>
          <Button onClick={() => window.location.reload()} size="small" sx={{ color: '#EF4444', fontWeight: 600 }}>
            Retry
          </Button>
        </Box>
      </Box>
    );
  }

  if (!data) {
    return (
      <Box sx={{ display: 'flex', flexDirection: 'column', justifyContent: 'center', alignItems: 'center', py: 12, gap: 2 }}>
        <CircularProgress size={32} sx={{ color: '#06B6D4' }} />
        <Typography variant="body2" sx={{ color: 'var(--text-dim)' }}>
          Loading dashboard analytics...
        </Typography>
      </Box>
    );
  }

  if (!data.hasAnalysis) {
    return (
      <Box>
        <Typography variant="h4" sx={{ mb: 0.5 }}>Dashboard</Typography>
        <Card>
          <CardContent sx={{ textAlign: 'center', py: 10, px: 3 }}>
            <Box
              sx={{
                width: 56,
                height: 56,
                borderRadius: '10px',
                margin: '0 auto',
                mb: 2.5,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                bgcolor: 'rgba(6, 182, 212, 0.1)',
                color: '#06B6D4',
                border: '1px solid rgba(6, 182, 212, 0.15)'
              }}
            >
              <ShieldIcon sx={{ fontSize: 28 }} />
            </Box>
            <Typography variant="h6" sx={{ mb: 1, color: 'var(--text-primary)' }}>
              No analysis completed yet
            </Typography>
            <Typography variant="body2" sx={{ color: 'var(--text-muted)', mb: 3, maxWidth: 400, mx: 'auto' }}>
              Run a fraud analysis to populate the dashboard with provider risk scores, predictions, and insights.
            </Typography>
            <Button component={RouterLink} to="/analysis" variant="contained" size="large"
              sx={{ bgcolor: '#06B6D4', color: '#0B101D', '&:hover': { bgcolor: '#22D3EE' } }}>
              Run Analysis
            </Button>
          </CardContent>
        </Card>
      </Box>
    );
  }

  const predictionData = Object.entries(data.predictionSummary || {}).map(([name, value]) => ({
    name,
    value
  }));
  const riskData = Object.entries(data.riskSummary || {}).map(([name, value]) => ({
    name,
    value,
    total: (data.highRisk || 0) + (data.mediumRisk || 0) + (data.lowRisk || 0)
  }));
  const xaiData = (data.explainableAiSummary || []).slice(0, 8).map((f) => ({
    feature: f.Feature,
    shap: Math.abs(f.SHAP_Value),
    rawShap: f.SHAP_Value
  }));
  const geoData = (data.geographicDistribution || [])
    .slice()
    .sort((a, b) => b.claimCount - a.claimCount)
    .slice(0, 12)
    .map((s) => ({ state: s.state, claims: s.claimCount, reimbursements: s.totalReimbursement }));

  const notFraudCount = data.predictionSummary?.['Not Fraud'] || 0;
  const totalPredictions = (data.fraudPredictions || 0) + notFraudCount;
  const nonFraudPct = totalPredictions > 0 ? ((notFraudCount / totalPredictions) * 100).toFixed(1) : '0.0';
  const highRiskPct = data.totalProviders > 0
    ? ((data.highRisk / data.totalProviders) * 100).toFixed(1)
    : '0.0';
  const fraudPct = data.totalProviders > 0
    ? ((data.fraudPredictions / data.totalProviders) * 100).toFixed(1)
    : '0.0';

  return (
    <Box>
      {/* Header */}
      <Box sx={{ mb: 3 }}>
        <Typography variant="h4" sx={{ mb: 0.5 }}>Dashboard</Typography>
        <Typography variant="body2" sx={{ color: 'var(--text-muted)' }}>
          Latest completed analysis{' '}
          <RouterLink
            to={`/analysis/${data.analysisId}`}
            style={{ color: '#22D3EE', fontWeight: 600, textDecoration: 'none' }}
          >
            {data.analysisId}
          </RouterLink>
        </Typography>
      </Box>

      {/* Quick Analysis Banner */}
      {geoData.length === 0 && (
        <Box
          sx={{
            display: 'flex',
            alignItems: 'center',
            gap: 1.5,
            px: 2.5,
            py: 1.5,
            mb: 2.5,
            bgcolor: '#281E0B',
            border: '1px solid rgba(245, 158, 11, 0.25)',
            borderRadius: 2
          }}
        >
          <InfoOutlinedIcon sx={{ fontSize: 18, color: '#F59E0B', flexShrink: 0 }} />
          <Box sx={{ flex: 1, minWidth: 0 }}>
            <Typography sx={{ fontSize: '0.8125rem', fontWeight: 600, color: '#FCD34D' }}>
              Quick Analysis Mode
            </Typography>
            <Typography sx={{ fontSize: '0.75rem', color: '#D97706' }}>
              43 features · Geography and reimbursement analytics unavailable
            </Typography>
          </Box>
          <Button
            component={RouterLink}
            to="/analysis"
            size="small"
            sx={{
              bgcolor: '#06B6D4',
              color: '#0B101D',
              fontWeight: 700,
              fontSize: '0.75rem',
              textTransform: 'none',
              px: 3,
              py: 1,
              borderRadius: '8px',
              flexShrink: 0,
              '&:hover': { bgcolor: '#22D3EE' }
            }}
          >
            Run Full Analysis
          </Button>
        </Box>
      )}

      {/* KPI Cards */}
      <Grid container spacing={2} sx={{ mb: 2.5 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            title="Providers Analyzed"
            value={data.totalProviders != null ? Number(data.totalProviders).toLocaleString() : '—'}
            sub={data.claimsSummary ? `${Number(data.claimsSummary.totalClaims).toLocaleString()} total claims` : 'Total providers in analysis'}
            icon={<PeopleIcon />}
            color="#06B6D4"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            title="High-Risk Providers"
            value={data.highRisk != null ? Number(data.highRisk).toLocaleString() : '0'}
            sub={`${highRiskPct}% of providers`}
            icon={<WarningIcon />}
            color="#EF4444"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            title="Fraud Predictions"
            value={data.fraudPredictions != null ? Number(data.fraudPredictions).toLocaleString() : '0'}
            sub={`${fraudPct}% of predictions`}
            icon={<ShieldIcon />}
            color="#EF4444"
          />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard
            title="Total Reimbursement"
            value={data.reimbursementSummary
              ? `$${(data.reimbursementSummary.totalReimbursement / 1e6).toFixed(2)}M`
              : '—'}
            sub={data.reimbursementSummary
              ? `avg $${Number(data.reimbursementSummary.averageReimbursementPerClaim).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })} / claim`
              : 'Unavailable in quick mode'}
            icon={<AttachMoneyIcon />}
            color="#06B6D4"
          />
        </Grid>
      </Grid>

      {/* Donut + Risk Bar */}
      <Grid container spacing={2} sx={{ mb: 2.5 }}>
        <Grid size={{ xs: 12, md: 5 }}>
          <Card>
            <CardContent sx={{ p: '20px !important' }}>
              <Typography variant="h6" sx={{ mb: 2 }}>Prediction Summary</Typography>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 3 }}>
                <Box sx={{ flex: '0 0 auto', position: 'relative', width: 200, height: 200 }}>
                  <ResponsiveContainer width={200} height={200}>
                    <PieChart>
                      <Pie
                        data={predictionData}
                        dataKey="value"
                        nameKey="name"
                        cx="50%"
                        cy="50%"
                        innerRadius={62}
                        outerRadius={88}
                        strokeWidth={0}
                        label={false}
                      >
                        {predictionData.map((entry, i) => (
                          <Cell key={entry.name} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                        ))}
                      </Pie>
                      <ReTooltip content={<PredictionTooltip />} />
                    </PieChart>
                  </ResponsiveContainer>
                  <Box
                    sx={{
                      position: 'absolute',
                      top: 0, left: 0, width: '100%', height: '100%',
                      display: 'flex', flexDirection: 'column',
                      alignItems: 'center', justifyContent: 'center',
                      pointerEvents: 'none'
                    }}
                  >
                    <Typography sx={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-primary)', lineHeight: 1.1 }}>
                      {nonFraudPct}%
                    </Typography>
                    <Typography sx={{ fontSize: '0.6875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
                      Non-Fraud
                    </Typography>
                  </Box>
                </Box>
                <Box sx={{ flex: 1 }}>
                  {predictionData.map((entry, i) => (
                    <Box key={entry.name} sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 1.5 }}>
                      <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: PIE_COLORS[i % PIE_COLORS.length], flexShrink: 0 }} />
                      <Box sx={{ flex: 1 }}>
                        <Typography sx={{ fontSize: '0.8125rem', fontWeight: 600, color: 'var(--text-secondary)' }}>
                          {entry.name}
                        </Typography>
                      </Box>
                      <Typography sx={{ fontSize: '0.875rem', fontWeight: 700, color: 'var(--text-primary)' }}>
                        {entry.value.toLocaleString()}
                      </Typography>
                    </Box>
                  ))}
                  <Box sx={{ mt: 1, pt: 1.5, borderTop: '1px solid var(--border-subtle)' }}>
                    <Typography sx={{ fontSize: '0.6875rem', color: 'var(--text-dim)' }}>
                      {totalPredictions.toLocaleString()} total predictions
                    </Typography>
                  </Box>
                </Box>
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 7 }}>
          <Card>
            <CardContent sx={{ p: '20px !important' }}>
              <Typography variant="h6" sx={{ mb: 2 }}>Risk Level Distribution</Typography>
              <ResponsiveContainer width="100%" height={240}>
                <BarChart data={riskData} margin={{ top: 20, right: 16, left: 0, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--grid-line)" vertical={false} />
                  <XAxis
                    dataKey="name"
                    axisLine={false}
                    tickLine={false}
                    tick={{ fontSize: 12, fill: 'var(--chart-label)', fontWeight: 600 }}
                  />
                  <YAxis
                    axisLine={false}
                    tickLine={false}
                    tick={{ fontSize: 11, fill: 'var(--chart-label-dim)' }}
                    width={45}
                  />
                  <ReTooltip content={<RiskBarTooltip />} cursor={{ fill: 'rgba(6, 182, 212, 0.04)' }} />
                  <Bar
                    dataKey="value"
                    name="Providers"
                    radius={[6, 6, 0, 0]}
                    barSize={52}
                    label={<CustomBarLabel />}
                  >
                    {riskData.map((entry) => (
                      <Cell key={entry.name} fill={COLORS[entry.name]} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
              <Box sx={{ display: 'flex', gap: 2, mt: 1.5, flexWrap: 'wrap' }}>
                {riskData.map((entry) => (
                  <Box key={entry.name} sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
                    <Box sx={{ width: 8, height: 8, borderRadius: '2px', bgcolor: COLORS[entry.name] }} />
                    <Typography sx={{ fontSize: '0.75rem', color: 'var(--text-muted)', fontWeight: 500 }}>
                      {entry.name}: <strong style={{ color: 'var(--text-secondary)' }}>{entry.value.toLocaleString()}</strong>
                    </Typography>
                  </Box>
                ))}
              </Box>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {/* Providers + SHAP */}
      <Grid container spacing={2} sx={{ mb: 2.5 }}>
        <Grid size={{ xs: 12, md: 7 }}>
          <Card>
            <CardContent sx={{ p: '20px !important' }}>
              <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mb: 2 }}>
                <Typography variant="h6">High-Risk Providers</Typography>
                <Button
                  component={RouterLink}
                  to="/providers"
                  size="small"
                  endIcon={<OpenInNewIcon sx={{ fontSize: '0.875rem !important' }} />}
                  sx={{ fontSize: '0.75rem', color: '#06B6D4', fontWeight: 600, textTransform: 'none' }}
                >
                  View All
                </Button>
              </Box>
              <TableContainer sx={{ mx: -0.5 }}>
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
                    {(data.topProviders || []).slice(0, 8).map((p) => (
                      <TableRow key={p.providerId} hover>
                        <TableCell>
                          <RouterLink
                            to={`/providers/${p.providerId}`}
                            style={{ fontWeight: 600, fontSize: '0.8125rem' }}
                          >
                            {p.providerId}
                          </RouterLink>
                        </TableCell>
                        <TableCell align="right" sx={{ fontWeight: 600 }}>
                          {p.riskScore.toFixed(2)}
                        </TableCell>
                        <TableCell align="right" sx={{ color: 'var(--text-muted)' }}>
                          {p.fraudProbability.toFixed(4)}
                        </TableCell>
                        <TableCell>
                          <Chip
                            label={p.prediction}
                            size="small"
                            sx={{
                              fontWeight: 600,
                              fontSize: '0.6875rem',
                              height: 22,
                              bgcolor: p.prediction === 'Fraud' ? 'rgba(239, 68, 68, 0.12)' : 'rgba(16, 185, 129, 0.12)',
                              color: p.prediction === 'Fraud' ? '#FCA5A5' : '#6EE7B7',
                              border: `1px solid ${p.prediction === 'Fraud' ? 'rgba(239, 68, 68, 0.2)' : 'rgba(16, 185, 129, 0.2)'}`
                            }}
                          />
                        </TableCell>
                        <TableCell><RiskBadge level={p.riskLevel} /></TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
              {(data.topProviders || []).length === 0 && (
                <Typography sx={{ textAlign: 'center', py: 4, color: 'var(--text-dim)', fontSize: '0.8125rem' }}>
                  No provider data available
                </Typography>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 5 }}>
          <Card>
            <CardContent sx={{ p: '20px !important' }}>
              <Typography variant="h6" sx={{ mb: 0.5 }}>Top Fraud Indicators</Typography>
              {data.topRiskProvider && (
                <Typography variant="caption" sx={{ color: 'var(--text-dim)', display: 'block', mb: 2 }}>
                  SHAP factors for {data.topRiskProvider.providerId}
                </Typography>
              )}
              {xaiData.length > 0 ? (
                <ResponsiveContainer width="100%" height={xaiData.length * 36 + 20}>
                  <BarChart data={xaiData} layout="vertical" margin={{ top: 0, right: 16, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--grid-line)" horizontal={false} />
                    <XAxis
                      type="number"
                      axisLine={false}
                      tickLine={false}
                      tick={{ fontSize: 11, fill: 'var(--chart-label-dim)' }}
                    />
                    <YAxis
                      type="category"
                      dataKey="feature"
                      width={130}
                      axisLine={false}
                      tickLine={false}
                      tick={{ fontSize: 11, fill: 'var(--chart-label)' }}
                    />
                    <ReTooltip
                      cursor={{ fill: 'rgba(6, 182, 212, 0.04)' }}
                      content={({ active, payload }) => {
                        if (!active || !payload || !payload.length) return null;
                        const d = payload[0].payload;
                        return (
                          <Box sx={{
                            bgcolor: 'var(--tooltip-bg)', color: 'var(--text-primary)', px: 1.5, py: 1,
                            borderRadius: '8px', fontSize: '0.75rem',
                            border: '1px solid var(--tooltip-border)',
                            boxShadow: '0 8px 24px rgba(0,0,0,0.15)'
                          }}>
                            <Typography sx={{ fontWeight: 600, fontSize: '0.75rem', color: 'var(--text-primary)' }}>
                              {d.feature}
                            </Typography>
                            <Typography sx={{ fontSize: '0.75rem', color: '#94A3B8' }}>
                              Impact: {d.rawShap > 0 ? '+' : ''}{d.rawShap.toFixed(4)}
                            </Typography>
                          </Box>
                        );
                      }}
                    />
                    <Bar dataKey="shap" name="Impact" fill="#06B6D4" radius={[0, 4, 4, 0]} barSize={20} />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <Box sx={{ textAlign: 'center', py: 6, color: 'var(--text-dim)' }}>
                  <Typography sx={{ fontSize: '0.8125rem' }}>
                    Explainability data not available
                  </Typography>
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {/* Geographic Data */}
      {geoData.length > 0 && (
        <Grid container spacing={2}>
          <Grid size={{ xs: 12 }}>
            <Card>
              <CardContent sx={{ p: '20px !important' }}>
                <Typography variant="h6" sx={{ mb: 2 }}>Claims by State</Typography>
                <ResponsiveContainer width="100%" height={300}>
                  <BarChart data={geoData} margin={{ top: 8, right: 16, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--grid-line)" vertical={false} />
                    <XAxis
                      dataKey="state"
                      axisLine={false}
                      tickLine={false}
                      tick={{ fontSize: 11, fill: 'var(--chart-label)' }}
                    />
                    <YAxis
                      axisLine={false}
                      tickLine={false}
                      tick={{ fontSize: 11, fill: 'var(--chart-label-dim)' }}
                      width={50}
                    />
                    <ReTooltip
                      cursor={{ fill: 'rgba(6, 182, 212, 0.04)' }}
                      content={({ active, payload, label }) => {
                        if (!active || !payload || !payload.length) return null;
                        return (
                          <Box sx={{
                            bgcolor: 'var(--tooltip-bg)', color: 'var(--text-primary)', px: 1.5, py: 1,
                            borderRadius: '8px', fontSize: '0.75rem', lineHeight: 1.6,
                            border: '1px solid var(--tooltip-border)',
                            boxShadow: '0 8px 24px rgba(0,0,0,0.15)'
                          }}>
                            <Typography sx={{ fontWeight: 600, fontSize: '0.75rem', color: 'var(--text-primary)', mb: 0.5 }}>
                              {label}
                            </Typography>
                            {payload.map((p) => (
                              <Typography key={p.dataKey} sx={{ fontSize: '0.75rem', color: '#94A3B8' }}>
                                {p.dataKey === 'claims' ? 'Claims' : 'Reimbursement'}: {p.value.toLocaleString()}
                              </Typography>
                            ))}
                          </Box>
                        );
                      }}
                    />
                    <Legend wrapperStyle={{ fontSize: '0.75rem', color: 'var(--text-muted)' }} />
                    <Bar dataKey="claims" name="Claims" fill="#06B6D4" radius={[4, 4, 0, 0]} barSize={20} />
                    <Bar dataKey="reimbursements" name="Reimbursement ($)" fill="#3B82F6" radius={[4, 4, 0, 0]} barSize={20} />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>
          </Grid>
        </Grid>
      )}
    </Box>
  );
}
