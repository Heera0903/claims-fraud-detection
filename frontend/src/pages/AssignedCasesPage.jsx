import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  Alert,
  Autocomplete,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  IconButton,
  MenuItem,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeleteIcon from '@mui/icons-material/Delete';
import RefreshIcon from '@mui/icons-material/Refresh';
import VisibilityIcon from '@mui/icons-material/Visibility';
import { apiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import CaseStatusBadge from '../components/CaseStatusBadge';
import casesApi from '../api/cases';
import '../styles/common/cases.css';

const STATUS_FILTERS = ['', 'ASSIGNED', 'IN_PROGRESS', 'SUBMITTED', 'APPROVED', 'REJECTED'];

function RiskChip({ level }) {
  return <span className={`fc-risk fc-risk--${String(level || '').toLowerCase()}`}>{level}</span>;
}

export default function AssignedCasesPage() {
  const { user } = useAuth();
  const canManage = user?.role === 'MANAGER' || user?.role === 'ADMIN';

  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [assigneeFilter, setAssigneeFilter] = useState('');
  const [investigators, setInvestigators] = useState([]);

  const [assignOpen, setAssignOpen] = useState(false);
  const [analyses, setAnalyses] = useState([]);
  const [providers, setProviders] = useState([]);
  const [analysisId, setAnalysisId] = useState('');
  const [providerIds, setProviderIds] = useState([]);
  const [assignedToId, setAssignedToId] = useState('');
  const [providersLoading, setProvidersLoading] = useState(false);
  const [assigning, setAssigning] = useState(false);
  const [assignError, setAssignError] = useState('');
  const [assignSuccess, setAssignSuccess] = useState('');

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const load = () => {
    setLoading(true);
    setError('');
    const params = {};
    if (statusFilter) params.status = statusFilter;
    if (canManage && assigneeFilter) params.assigneeId = assigneeFilter;
    casesApi
      .listCases(params)
      .then((res) => setRows(res.data || []))
      .catch((err) => setError(apiError(err)))
      .finally(() => setLoading(false));
  };

  useEffect(load, [statusFilter, assigneeFilter, canManage]);

  useEffect(() => {
    if (canManage) {
      casesApi
        .listInvestigators()
        .then((res) => setInvestigators(res.data || []))
        .catch(() => setInvestigators([]));
    }
  }, [canManage]);

  const openAssign = () => {
    setAssignError('');
    setAssignSuccess('');
    setAnalysisId('');
    setProviderIds([]);
    setAssignedToId('');
    setProviders([]);
    casesApi
      .listCompletedAnalyses()
      .then((res) => setAnalyses(res.data || []))
      .catch((err) => setAssignError(apiError(err)));
    setAssignOpen(true);
  };

  const onAnalysisChange = (value) => {
    setAnalysisId(value);
    setProviderIds([]);
    setProviders([]);
    if (!value) return;
    setProvidersLoading(true);
    casesApi
      .listAvailableProviders(value)
      .then((res) => setProviders(res.data || []))
      .catch((err) => setAssignError(apiError(err)))
      .finally(() => setProvidersLoading(false));
  };

  const handleAssign = async () => {
    setAssignError('');
    setAssignSuccess('');
    setAssigning(true);
    try {
      const res = await casesApi.assignCasesBatch({
        analysisId,
        providerIds: providerIds.map((p) => p.providerId),
        assignedToId
      });
      const created = (res.data?.created || []).length;
      const skipped = (res.data?.skipped || []).length;
      const message =
        skipped > 0
          ? `Created ${created} case(s). Skipped ${skipped} provider(s) already assigned or unavailable.`
          : `Created ${created} case(s).`;
      setAssignSuccess(message);
      setAssignOpen(false);
      load();
    } catch (err) {
      setAssignError(apiError(err));
    } finally {
      setAssigning(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await casesApi.deleteCase(deleteTarget.id);
      setAssignSuccess(
        `Deleted case #${deleteTarget.id} for provider ${deleteTarget.providerId}.`
      );
      setDeleteTarget(null);
      load();
    } catch (err) {
      setAssignError(apiError(err));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <Box className="fc-page">
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Assigned Cases</h2>
          <p className="fc-page-subtitle">
            {canManage
              ? 'Assign providers to investigators and track the investigation workflow.'
              : 'Providers assigned to you for investigation.'}
          </p>
        </div>
        <div className="fc-toolbar">
          {canManage && (
            <Button variant="contained" startIcon={<AddIcon />} onClick={openAssign}>
              Assign Cases
            </Button>
          )}
          <Button startIcon={<RefreshIcon />} onClick={load}>
            Refresh
          </Button>
        </div>
      </div>

      {error && (
        <Alert severity="error" className="fc-alert">
          {error}
        </Alert>
      )}

      {assignSuccess && (
        <Alert severity="success" className="fc-alert">
          {assignSuccess}
        </Alert>
      )}

      <div className="fc-card">
        <div className="fc-card-body">
          <div className="fc-toolbar" style={{ marginBottom: 16 }}>
            <TextField
              select
              label="Status"
              size="small"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              sx={{ minWidth: 160 }}
            >
              <MenuItem value="">All statuses</MenuItem>
              {STATUS_FILTERS.filter(Boolean).map((s) => (
                <MenuItem key={s} value={s}>
                  {s}
                </MenuItem>
              ))}
            </TextField>
            {canManage && (
              <TextField
                select
                label="Investigator"
                size="small"
                value={assigneeFilter}
                onChange={(e) => setAssigneeFilter(e.target.value)}
                sx={{ minWidth: 180 }}
              >
                <MenuItem value="">All investigators</MenuItem>
                {investigators.map((i) => (
                  <MenuItem key={i.id} value={i.id}>
                    {i.username}
                  </MenuItem>
                ))}
              </TextField>
            )}
            {!loading && (
              <Typography variant="body2" className="fc-muted" sx={{ ml: 'auto', alignSelf: 'center' }}>
                {rows.length} case{rows.length === 1 ? '' : 's'}
              </Typography>
            )}
          </div>

          {loading ? (
            <div className="fc-loading">
              <CircularProgress />
            </div>
          ) : rows.length === 0 ? (
            <div className="fc-empty">
              No cases found.
              {canManage && (
                <div style={{ marginTop: 12 }}>
                  <Button variant="contained" startIcon={<AddIcon />} onClick={openAssign}>
                    Assign Cases
                  </Button>
                </div>
              )}
            </div>
          ) : (
            <TableContainer>
              <Table className="fc-table">
                <TableHead>
                  <TableRow>
                    <TableCell>Case</TableCell>
                    <TableCell>Provider</TableCell>
                    <TableCell>Risk Score</TableCell>
                    <TableCell>Risk Level</TableCell>
                    <TableCell>Assigned By</TableCell>
                    <TableCell>Assigned To</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Assigned At</TableCell>
                    <TableCell align="right">Actions</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {rows.map((c) => (
                    <TableRow key={c.id} hover>
                      <TableCell>#{c.id}</TableCell>
                      <TableCell>
                        <RouterLink className="fc-link" to={`/cases/${c.id}`}>
                          {c.providerId}
                        </RouterLink>
                      </TableCell>
                      <TableCell>{c.riskScore != null ? c.riskScore.toFixed(2) : '-'}</TableCell>
                      <TableCell><RiskChip level={c.riskLevel} /></TableCell>
                      <TableCell>{c.assignedByName}</TableCell>
                      <TableCell>{c.assignedToName}</TableCell>
                      <TableCell><CaseStatusBadge status={c.status} /></TableCell>
                      <TableCell className="fc-muted">
                        {c.assignedAt ? new Date(c.assignedAt).toLocaleString() : '-'}
                      </TableCell>
                      <TableCell align="right">
                        <Tooltip title="View case">
                          <IconButton
                            size="small"
                            component={RouterLink}
                            to={`/cases/${c.id}`}
                            aria-label="View case"
                          >
                            <VisibilityIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                        {canManage && (
                          <Tooltip title="Delete case">
                            <IconButton
                              size="small"
                              color="error"
                              aria-label="Delete case"
                              onClick={() => setDeleteTarget(c)}
                            >
                              <DeleteIcon fontSize="small" />
                            </IconButton>
                          </Tooltip>
                        )}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </div>
      </div>

      <Dialog open={assignOpen} onClose={() => setAssignOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>Assign Cases</DialogTitle>
        <DialogContent>
          {assignError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {assignError}
            </Alert>
          )}
          <TextField
            select
            label="Analysis (completed)"
            fullWidth
            margin="dense"
            value={analysisId}
            onChange={(e) => onAnalysisChange(e.target.value)}
          >
            <MenuItem value="">Select analysis</MenuItem>
            {analyses.map((a) => (
              <MenuItem key={a.analysisId} value={a.analysisId}>
                {a.analysisId} ({a.mode}) — {new Date(a.createdAt).toLocaleDateString()}
              </MenuItem>
            ))}
          </TextField>
          <Autocomplete
            multiple
            fullWidth
            options={providers}
            getOptionLabel={(p) => `${p.providerId} — score ${p.riskScore != null ? p.riskScore.toFixed(2) : '-'} (${p.riskLevel})`}
            value={providerIds}
            onChange={(e, value) => setProviderIds(value)}
            loading={providersLoading}
            disableCloseOnSelect
            renderInput={(params) => (
              <TextField
                {...params}
                margin="dense"
                label="Providers"
                placeholder="Select providers"
                helperText={providersLoading ? 'Loading providers...' : 'Already-assigned providers are skipped automatically.'}
              />
            )}
          />
          <TextField
            select
            label="Investigator"
            fullWidth
            margin="dense"
            value={assignedToId}
            onChange={(e) => setAssignedToId(e.target.value)}
          >
            <MenuItem value="">Select investigator</MenuItem>
            {investigators.map((i) => (
              <MenuItem key={i.id} value={i.id}>
                {i.username} ({i.email})
              </MenuItem>
            ))}
          </TextField>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setAssignOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleAssign}
            disabled={!analysisId || providerIds.length === 0 || !assignedToId || assigning}
          >
            Assign {providerIds.length > 0 ? providerIds.length : ''} Case{providerIds.length === 1 ? '' : 's'}
          </Button>
        </DialogActions>
      </Dialog>
      <Dialog open={!!deleteTarget} onClose={() => setDeleteTarget(null)} fullWidth maxWidth="xs">
        <DialogTitle>Delete case?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            This will permanently remove case #{deleteTarget?.id} for provider{' '}
            <strong>{deleteTarget?.providerId}</strong> (assigned to {deleteTarget?.assignedToName}).
            All notes, the report and the timeline for this case will be deleted. The provider can
            then be assigned again if needed.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDeleteTarget(null)} disabled={deleting}>
            Cancel
          </Button>
          <Button
            variant="contained"
            color="error"
            startIcon={<DeleteIcon />}
            onClick={handleDelete}
            disabled={deleting}
          >
            {deleting ? 'Deleting...' : 'Delete Case'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
