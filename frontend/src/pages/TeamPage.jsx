import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import PersonAddIcon from '@mui/icons-material/PersonAdd';
import PersonRemoveIcon from '@mui/icons-material/PersonRemove';
import RefreshIcon from '@mui/icons-material/Refresh';
import casesApi from '../api/cases';
import { apiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import '../styles/common/cases.css';
import '../styles/manager/team.css';
import '../styles/admin/admin.css';

const TYPE_DOT = {
  LOGIN: 'login',
  CASE_ASSIGNED: 'case_assigned',
  CASE_STARTED: 'case_started',
  NOTE_ADDED: 'note_added',
  REPORT_SUBMITTED: 'report_submitted',
  REPORT_APPROVED: 'report_approved',
  REPORT_REJECTED: 'report_rejected'
};

function fmt(value) {
  return value ? new Date(value).toLocaleString() : '—';
}

export default function TeamPage() {
  const { user } = useAuth();
  const isManager = user?.role === 'MANAGER';

  const [performance, setPerformance] = useState([]);
  const [activities, setActivities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [members, setMembers] = useState([]);
  const [membersLoading, setMembersLoading] = useState(isManager);
  const [membersError, setMembersError] = useState('');
  const [memberBusy, setMemberBusy] = useState(null);

  const load = () => {
    setLoading(true);
    setError('');
    Promise.all([casesApi.investigatorPerformance(), casesApi.teamActivity(100)])
      .then(([perf, act]) => {
        setPerformance(perf.data || []);
        setActivities(act.data || []);
      })
      .catch((err) => setError(err?.response?.data?.message || err.message))
      .finally(() => setLoading(false));
  };

  const loadMembers = () => {
    if (!isManager) return;
    setMembersLoading(true);
    setMembersError('');
    casesApi
      .listTeamMembers()
      .then((res) => setMembers(res.data || []))
      .catch((err) => setMembersError(apiError(err)))
      .finally(() => setMembersLoading(false));
  };

  useEffect(load, []);

  useEffect(() => {
    if (isManager) {
      loadMembers();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isManager]);

  const handleToggleMember = async (m) => {
    setMemberBusy(m.id);
    setMembersError('');
    try {
      if (m.onTeam) {
        await casesApi.removeTeamMember(m.id);
      } else {
        await casesApi.addTeamMember(m.id);
      }
      loadMembers();
      load();
    } catch (err) {
      setMembersError(apiError(err));
    } finally {
      setMemberBusy(null);
    }
  };

  const totalAssigned = performance.reduce((s, p) => s + p.assignedFiles, 0);
  const totalPending = performance.reduce((s, p) => s + p.pendingFiles, 0);
  const totalCompleted = performance.reduce((s, p) => s + p.completedFiles, 0);

  return (
    <Box className="fc-page">
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Team Overview</h2>
          <p className="fc-page-subtitle">
            Investigator performance and team activity.
          </p>
        </div>
        <div className="fc-toolbar">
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

      {isManager && (
        <div className="fc-card" style={{ marginBottom: 16 }}>
          <div className="fc-card-header">
            <h3 className="fc-card-title">Manage Team</h3>
          </div>
          <div className="fc-card-body">
            {membersError && (
              <Alert severity="error" className="fc-alert">
                {membersError}
              </Alert>
            )}
            {membersLoading ? (
              <div className="fc-loading">
                <CircularProgress />
              </div>
            ) : members.length === 0 ? (
              <div className="fc-empty">No investigators found.</div>
            ) : (
              <TableContainer>
                <Table className="fc-table">
                  <TableHead>
                    <TableRow>
                      <TableCell>Investigator</TableCell>
                      <TableCell>Email</TableCell>
                      <TableCell>Team</TableCell>
                      <TableCell align="right">Action</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {members.map((m) => (
                      <TableRow key={m.id} hover>
                        <TableCell>{m.username}</TableCell>
                        <TableCell className="fc-muted">{m.email}</TableCell>
                        <TableCell>
                          {m.onTeam ? (
                            <Chip label="On my team" size="small" color="success" variant="outlined" />
                          ) : (
                            <Chip label="Not on team" size="small" variant="outlined" />
                          )}
                        </TableCell>
                        <TableCell align="right">
                          {m.onTeam ? (
                            <Button
                              size="small"
                              variant="outlined"
                              color="error"
                              startIcon={<PersonRemoveIcon />}
                              disabled={memberBusy === m.id}
                              onClick={() => handleToggleMember(m)}
                            >
                              {memberBusy === m.id ? 'Removing...' : 'Remove'}
                            </Button>
                          ) : (
                            <Button
                              size="small"
                              variant="contained"
                              startIcon={<PersonAddIcon />}
                              disabled={memberBusy === m.id}
                              onClick={() => handleToggleMember(m)}
                            >
                              {memberBusy === m.id ? 'Adding...' : 'Add'}
                            </Button>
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
      )}

      {loading ? (
        <div className="fc-loading">
          <CircularProgress />
        </div>
      ) : (
        <>
          <div className="team-kpi-row">
            <div className="team-kpi">
              <div className="team-kpi-label">Investigators</div>
              <div className="team-kpi-value">{performance.length}</div>
            </div>
            <div className="team-kpi">
              <div className="team-kpi-label">Assigned Files</div>
              <div className="team-kpi-value">{totalAssigned}</div>
            </div>
            <div className="team-kpi">
              <div className="team-kpi-label">Pending Files</div>
              <div className="team-kpi-value">{totalPending}</div>
            </div>
            <div className="team-kpi">
              <div className="team-kpi-label">Completed Files</div>
              <div className="team-kpi-value">{totalCompleted}</div>
            </div>
          </div>

          <div className="fc-card">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Investigator Performance</h3>
            </div>
            <div className="fc-card-body">
              {performance.length === 0 ? (
                <div className="fc-empty">No investigators found.</div>
              ) : (
                <TableContainer>
                  <Table className="fc-table">
                    <TableHead>
                      <TableRow>
                        <TableCell>Investigator</TableCell>
                        <TableCell>Email</TableCell>
                        <TableCell>Assigned Files</TableCell>
                        <TableCell>Pending Files</TableCell>
                        <TableCell>Completed Files</TableCell>
                        <TableCell>Last Login</TableCell>
                        <TableCell>Login Count</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {performance.map((p) => (
                        <TableRow key={p.userId} hover>
                          <TableCell>{p.username}</TableCell>
                          <TableCell className="fc-muted">{p.email}</TableCell>
                          <TableCell>{p.assignedFiles}</TableCell>
                          <TableCell>{p.pendingFiles}</TableCell>
                          <TableCell>{p.completedFiles}</TableCell>
                          <TableCell className="fc-muted">{fmt(p.lastLogin)}</TableCell>
                          <TableCell>{p.loginCount}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              )}
            </div>
          </div>

          <div className="fc-card">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Team Activity</h3>
            </div>
            <div className="fc-card-body">
              {activities.length === 0 ? (
                <div className="fc-empty">No activity recorded yet.</div>
              ) : (
                <div className="team-activity-list">
                  {activities.map((a) => (
                    <div key={a.id} className="team-activity-item">
                      <span
                        className={`team-activity-dot team-activity-dot--${
                          TYPE_DOT[a.activityType] || 'login'
                        }`}
                      />
                      <div>
                        <div className="team-activity-text">
                          <span className="team-activity-username">{a.username}</span>{' '}
                          {a.description}
                        </div>
                        <div className="team-activity-date">{fmt(a.createdAt)}</div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </Box>
  );
}
