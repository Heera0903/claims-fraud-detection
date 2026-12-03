import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  Box,
  Typography,
  Card,
  CardContent,
  TextField,
  MenuItem,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TablePagination,
  TableSortLabel,
  Alert,
  CircularProgress,
  InputAdornment,
  Chip
} from '@mui/material';
import SearchIcon from '@mui/icons-material/Search';
import client from '../api/client';
import RiskBadge from '../components/RiskBadge';

export default function ProvidersPage() {
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [search, setSearch] = useState('');
  const [riskLevel, setRiskLevel] = useState('');
  const [sortBy, setSortBy] = useState('riskScore');
  const [sortDir, setSortDir] = useState('desc');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [hasAnalysis, setHasAnalysis] = useState(true);

  const load = () => {
    setLoading(true);
    setError('');
    const params = new URLSearchParams({
      page,
      size,
      sort: `${sortBy},${sortDir}`
    });
    if (search) params.set('search', search);
    if (riskLevel) params.set('riskLevel', riskLevel);

    client
      .get(`/providers?${params.toString()}`)
      .then((res) => {
        setRows(res.data.content);
        setTotal(res.data.totalElements);
        setHasAnalysis(true);
      })
      .catch((err) => {
        if (err.response && err.response.status === 404) {
          setHasAnalysis(false);
        } else {
          setError(err.response?.data?.message || err.message);
        }
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    const timer = setTimeout(load, search ? 300 : 0);
    return () => clearTimeout(timer);
  }, [page, size, search, riskLevel, sortBy, sortDir]);

  const handleSort = (col) => {
    if (sortBy === col) {
      setSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortBy(col);
      setSortDir('desc');
    }
  };

  if (!hasAnalysis) {
    return (
      <Box>
        <Typography variant="h5" gutterBottom>Providers</Typography>
        <Card><CardContent><Typography color="text.secondary">No completed analysis found.</Typography></CardContent></Card>
      </Box>
    );
  }

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Provider Risk Scoring
      </Typography>
      <Card>
        <CardContent>
          <Box sx={{ display: 'flex', gap: 2, mb: 2, flexWrap: 'wrap' }}>
            <TextField
              label="Search Provider ID"
              value={search}
              onChange={(e) => { setSearch(e.target.value); setPage(0); }}
              size="small"
              sx={{ minWidth: 260 }}
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment>
                )
              }}
            />
            <TextField
              select
              label="Risk Level"
              value={riskLevel}
              onChange={(e) => { setRiskLevel(e.target.value); setPage(0); }}
              size="small"
              sx={{ minWidth: 160 }}
            >
              <MenuItem value="">All</MenuItem>
              <MenuItem value="HIGH">HIGH</MenuItem>
              <MenuItem value="MEDIUM">MEDIUM</MenuItem>
              <MenuItem value="LOW">LOW</MenuItem>
            </TextField>
            <Chip label={`${total} providers`} variant="outlined" />
          </Box>

          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

          {loading ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell sortDirection={sortBy === 'providerId' ? sortDir : false}>
                      <TableSortLabel active={sortBy === 'providerId'} direction={sortBy === 'providerId' ? sortDir : 'asc'} onClick={() => handleSort('providerId')}>
                        Provider
                      </TableSortLabel>
                    </TableCell>
                    <TableCell align="right" sortDirection={sortBy === 'riskScore' ? sortDir : false}>
                      <TableSortLabel active={sortBy === 'riskScore'} direction={sortBy === 'riskScore' ? sortDir : 'asc'} onClick={() => handleSort('riskScore')}>
                        Risk Score
                      </TableSortLabel>
                    </TableCell>
                    <TableCell align="right">
                      Probability
                    </TableCell>
                    <TableCell>Prediction</TableCell>
                    <TableCell>Risk Level</TableCell>
                    <TableCell>Actions</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {rows.map((p) => (
                    <TableRow key={p.providerId} hover>
                      <TableCell>{p.providerId}</TableCell>
                      <TableCell align="right">{p.riskScore.toFixed(2)}</TableCell>
                      <TableCell align="right">{p.fraudProbability.toFixed(4)}</TableCell>
                      <TableCell>{p.prediction}</TableCell>
                      <TableCell><RiskBadge level={p.riskLevel} /></TableCell>
                      <TableCell>
                        <RouterLink to={`/providers/${p.providerId}`}>Details</RouterLink>
                      </TableCell>
                    </TableRow>
                  ))}
                  {rows.length === 0 && (
                    <TableRow><TableCell colSpan={6} align="center">No providers match the filters.</TableCell></TableRow>
                  )}
                </TableBody>
              </Table>
            </TableContainer>
          )}

          <TablePagination
            component="div"
            count={total}
            page={page}
            rowsPerPage={size}
            onPageChange={(_, p) => setPage(p)}
            onRowsPerPageChange={(e) => { setSize(parseInt(e.target.value, 10)); setPage(0); }}
            rowsPerPageOptions={[5, 10, 25, 50]}
          />
        </CardContent>
      </Card>
    </Box>
  );
}
