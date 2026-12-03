import { useEffect, useMemo, useState } from 'react';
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
  TextField,
  InputAdornment,
  Chip
} from '@mui/material';
import SearchIcon from '@mui/icons-material/Search';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, Cell } from 'recharts';
import client from '../api/client';
import StatCard from '../components/StatCard';
import { riskColors } from '../theme';

export default function GeographicPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [countySearch, setCountySearch] = useState('');

  useEffect(() => {
    client
      .get('/geographic/state')
      .then((res) => setData(res.data))
      .catch((err) => setError(err.response?.data?.message || err.message));
  }, []);

  const filteredCounties = useMemo(() => {
    if (!data) return [];
    const q = countySearch.trim().toLowerCase();
    if (!q) return data.counties;
    return data.counties.filter(
      (c) => c.state.toLowerCase().includes(q) || c.county.toLowerCase().includes(q)
    );
  }, [data, countySearch]);

  if (error) return <Alert severity="error">{error}</Alert>;
  if (!data) return <Box sx={{ display: 'flex', justifyContent: 'center', py: 10 }}><CircularProgress /></Box>;

  const meta = data.metadata || {};
  const hasGeography = data.states?.length > 0 || data.counties?.length > 0;

  const topStates = (data.states || [])
    .slice()
    .sort((a, b) => b.claimCount - a.claimCount)
    .slice(0, 12);

  const sortedStates = (data.states || []).slice().sort((a, b) => b.claimCount - a.claimCount);

  const modeLabel = data.mode === 'full_analysis' ? 'Full Analysis' : data.mode === 'quick_analysis' ? 'Quick Analysis' : data.mode || 'Analysis';

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Geographic Distribution of Claims
      </Typography>

      {!hasGeography ? (
        <>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
            Geographic data is available only for Full Analysis runs.
          </Typography>
          <Alert severity="info" icon={false} sx={{ mb: 2 }}>
            Displaying data from <strong>{data.analysisId}</strong> · {modeLabel}
            {data.createdAt ? <> · {new Date(data.createdAt).toLocaleString()}</> : null}
          </Alert>
          <Alert severity="info" sx={{ mb: 2 }}>
            No geographic breakdown is available for this analysis. Geography is only captured for Full analyses
            that include beneficiary location data.
          </Alert>
        </>
      ) : data.latestRunMode && data.latestRunMode !== 'full_analysis' ? (
        <Alert severity="info" icon={false} sx={{ mb: 2 }}>
          Displaying geographic data from <strong>{data.analysisId}</strong> · {modeLabel}
          {data.createdAt ? <> · {new Date(data.createdAt).toLocaleString()}</> : null}
        </Alert>
      ) : null}

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="Total Claims" value={(meta.totalClaims || 0).toLocaleString()} />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="Geographic Coverage" value={`${meta.geographicCoveragePercentage || 0}%`} sub={`${meta.claimsWithGeography || 0} claims mapped`} />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="States Found" value={meta.statesFound || 0} />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard title="State/County Combos" value={meta.countiesFound || 0} />
        </Grid>
      </Grid>

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <Grid size={{ xs: 12 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Top 12 States by Claim Volume
              </Typography>
              {hasGeography ? (
                <ResponsiveContainer width="100%" height={320}>
                  <BarChart data={topStates}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="state" />
                    <YAxis />
                    <Tooltip />
                    <Legend />
                    <Bar dataKey="claimCount" name="Claims" fill="#1a56db" />
                    <Bar dataKey="highRiskProviderClaims" name="High-risk claims" fill="#d32f2f" />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <Box sx={{ py: 8, textAlign: 'center', color: 'text.secondary' }}>
                  No state/county distribution available for this analysis.
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 6 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                State Summary
              </Typography>
              <TableContainer sx={{ maxHeight: 460 }}>
                <Table size="small" stickyHeader>
                  <TableHead>
                    <TableRow>
                      <TableCell>State</TableCell>
                      <TableCell align="right">Claims</TableCell>
                      <TableCell align="right">Providers</TableCell>
                      <TableCell align="right">Reimbursement</TableCell>
                      <TableCell align="right">High-Risk</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {sortedStates.map((s) => (
                      <TableRow key={s.state} hover>
                        <TableCell>{s.state}</TableCell>
                        <TableCell align="right">{s.claimCount.toLocaleString()}</TableCell>
                        <TableCell align="right">{s.uniqueProviders}</TableCell>
                        <TableCell align="right">${(s.totalReimbursement / 1e6).toFixed(2)}M</TableCell>
                        <TableCell align="right">
                          <Chip
                            size="small"
                            label={`${s.highRiskProviders} providers`}
                            sx={{
                              color: s.highRiskProviders > 0 ? riskColors.HIGH : riskColors.LOW,
                              bgcolor: s.highRiskProviders > 0 ? '#fdecea' : '#e8f5e9',
                              fontWeight: 600
                            }}
                          />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 6 }}>
          <Card>
            <CardContent>
              <Box display="flex" alignItems="center" justifyContent="space-between" mb={2}>
                <Typography variant="h6">County Summary</Typography>
                <TextField
                  label="Filter state/county"
                  value={countySearch}
                  onChange={(e) => setCountySearch(e.target.value)}
                  size="small"
                  InputProps={{
                    startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment>
                  }}
                />
              </Box>
              <TableContainer sx={{ maxHeight: 460 }}>
                <Table size="small" stickyHeader>
                  <TableHead>
                    <TableRow>
                      <TableCell>State</TableCell>
                      <TableCell>County</TableCell>
                      <TableCell align="right">Claims</TableCell>
                      <TableCell align="right">Reimbursement</TableCell>
                      <TableCell align="right">High-Risk</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {filteredCounties.slice(0, 200).map((c, i) => (
                      <TableRow key={`${c.state}-${c.county}-${i}`} hover>
                        <TableCell>{c.state}</TableCell>
                        <TableCell>{c.county}</TableCell>
                        <TableCell align="right">{c.claimCount.toLocaleString()}</TableCell>
                        <TableCell align="right">${(c.totalReimbursement / 1e3).toFixed(1)}K</TableCell>
                        <TableCell align="right">
                          <Chip
                            size="small"
                            label={`${c.highRiskProviders}`}
                            sx={{
                              color: c.highRiskProviders > 0 ? riskColors.HIGH : riskColors.LOW,
                              bgcolor: c.highRiskProviders > 0 ? '#fdecea' : '#e8f5e9',
                              fontWeight: 600
                            }}
                          />
                        </TableCell>
                      </TableRow>
                    ))}
                    {filteredCounties.length === 0 && (
                      <TableRow><TableCell colSpan={5} align="center">No counties match.</TableCell></TableRow>
                    )}
                  </TableBody>
                </Table>
              </TableContainer>
              {filteredCounties.length > 200 && (
                <Typography variant="caption" color="text.secondary">
                  Showing first 200 of {filteredCounties.length} county rows.
                </Typography>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
}
