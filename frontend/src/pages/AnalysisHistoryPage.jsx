import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  Box,
  Typography,
  Card,
  CardContent,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Alert,
  CircularProgress,
  Chip
} from '@mui/material';
import client from '../api/client';

function statusColor(status) {
  switch (status) {
    case 'COMPLETED': return 'success';
    case 'PROCESSING': case 'PENDING': return 'info';
    case 'FAILED': return 'error';
    default: return 'default';
  }
}

export default function AnalysisHistoryPage() {
  const [rows, setRows] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    client
      .get('/analysis')
      .then((res) => setRows(res.data || []))
      .catch((err) => setError(err.response?.data?.message || err.message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <Box>
      <Typography variant="h5" gutterBottom>
        Analysis History
      </Typography>
      <Card>
        <CardContent>
          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
          {loading ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}><CircularProgress /></Box>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Analysis ID</TableCell>
                    <TableCell>Mode</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell align="right">Providers</TableCell>
                    <TableCell align="right">Fraud</TableCell>
                    <TableCell align="right">High Risk</TableCell>
                    <TableCell>Top Provider</TableCell>
                    <TableCell>Initiated By</TableCell>
                    <TableCell>Completed</TableCell>
                    <TableCell>Actions</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {rows.map((a) => (
                    <TableRow key={a.analysisId} hover>
                      <TableCell>{a.analysisId}</TableCell>
                      <TableCell>{a.mode}</TableCell>
                      <TableCell><Chip size="small" label={a.status} color={statusColor(a.status)} /></TableCell>
                      <TableCell align="right">{a.rowsProcessed}</TableCell>
                      <TableCell align="right">{a.fraudCount}</TableCell>
                      <TableCell align="right">{a.highRiskCount}</TableCell>
                      <TableCell>{a.topRiskProviderId}</TableCell>
                      <TableCell>{a.initiatedBy}</TableCell>
                      <TableCell>{a.completedAt ? new Date(a.completedAt).toLocaleString() : '—'}</TableCell>
                      <TableCell>
                        {a.status === 'COMPLETED' ? (
                          <RouterLink to={`/analysis/${a.analysisId}`}>View</RouterLink>
                        ) : (
                          <Typography variant="caption" color="text.secondary">—</Typography>
                        )}
                      </TableCell>
                    </TableRow>
                  ))}
                  {rows.length === 0 && (
                    <TableRow><TableCell colSpan={10} align="center">No analyses run yet.</TableCell></TableRow>
                  )}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>
    </Box>
  );
}
