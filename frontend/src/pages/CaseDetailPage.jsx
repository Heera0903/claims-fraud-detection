import { useEffect, useState } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField
} from '@mui/material';
import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import CheckIcon from '@mui/icons-material/Check';
import CloseIcon from '@mui/icons-material/Close';
import PlayArrowIcon from '@mui/icons-material/PlayArrow';
import SendIcon from '@mui/icons-material/Send';
import { useAuth } from '../auth/AuthContext';
import CaseStatusBadge from '../components/CaseStatusBadge';
import casesApi from '../api/cases';
import '../styles/common/cases.css';
import '../styles/investigator/notes.css';
import '../styles/manager/review.css';
import '../styles/admin/admin.css';

function RiskChip({ level }) {
  return <span className={`fc-risk fc-risk--${String(level || '').toLowerCase()}`}>{level}</span>;
}

function fmt(value) {
  return value ? new Date(value).toLocaleString() : '-';
}

const METRIC_LABELS = {
  inpatient_total_reimbursement: 'Total Inpatient Reimbursement',
  outpatient_total_reimbursement: 'Total Outpatient Reimbursement',
  inpatient_avg_reimbursement: 'Avg Inpatient Reimbursement per Claim',
  inpatient_max_reimbursement: 'Max Inpatient Reimbursement',
  outpatient_avg_reimbursement: 'Avg Outpatient Reimbursement per Claim',
  outpatient_max_reimbursement: 'Max Outpatient Reimbursement',
  reimbursement_per_claim: 'Reimbursement per Claim',
  reimbursement_per_beneficiary: 'Reimbursement per Beneficiary',
  avg_ip_annual_reimbursement: 'Avg Inpatient Annual Reimbursement',
  avg_op_annual_reimbursement: 'Avg Outpatient Annual Reimbursement',
  inpatient_claim_count: 'Inpatient Claims',
  outpatient_claim_count: 'Outpatient Claims',
  inpatient_unique_beneficiaries: 'Inpatient Unique Beneficiaries',
  outpatient_unique_beneficiaries: 'Outpatient Unique Beneficiaries',
  total_unique_beneficiaries: 'Total Unique Beneficiaries',
  claims_per_beneficiary: 'Claims per Beneficiary',
  avg_beneficiary_age: 'Avg Beneficiary Age',
  avg_part_a_months: 'Avg Part A Months',
  avg_part_b_months: 'Avg Part B Months',
  max_length_of_stay: 'Max Length of Stay (days)',
  avg_length_of_stay: 'Avg Length of Stay (days)',
  min_length_of_stay: 'Min Length of Stay (days)',
  avg_chronic_condition_count: 'Avg Chronic Conditions',
  max_chronic_condition_count: 'Max Chronic Conditions',
  inpatient_claim_ratio: 'Inpatient Claim Ratio',
  avg_ip_annual_deductible: 'Avg Inpatient Annual Deductible',
  avg_op_annual_deductible: 'Avg Outpatient Annual Deductible'
};

function metricInfo(feature) {
  const label =
    METRIC_LABELS[feature] ||
    feature
      .split('_')
      .map((w) => (w ? w[0].toUpperCase() + w.slice(1) : w))
      .join(' ');
  let format = 'decimal';
  if (/reimbursement|deductible/.test(feature)) format = 'currency';
  else if (/_count$|_months$|_years$|beneficiaries|diagnoses|procedures|age$/.test(feature)) format = 'integer';
  return { label, format };
}

function fmtMetric(value, format) {
  if (value === null || value === undefined || value === '' || Number.isNaN(Number(value))) return '-';
  const num = Number(value);
  if (format === 'currency') {
    return `$${num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }
  if (format === 'integer') return num.toLocaleString(undefined, { maximumFractionDigits: 0 });
  return num.toLocaleString(undefined, { maximumFractionDigits: 2 });
}

export default function CaseDetailPage() {
  const { caseId } = useParams();
  const { user } = useAuth();
  const canManage = user?.role === 'MANAGER' || user?.role === 'ADMIN';

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [acting, setActing] = useState(false);

  const [noteText, setNoteText] = useState('');
  const [reportForm, setReportForm] = useState({ summary: '', findings: '', recommendation: '' });
  const [reviewComment, setReviewComment] = useState('');
  const [actionError, setActionError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    casesApi
      .getCase(caseId)
      .then((res) => {
        setData(res.data);
        if (res.data?.report) {
          setReportForm({
            summary: res.data.report.summary || '',
            findings: res.data.report.findings || '',
            recommendation: res.data.report.recommendation || ''
          });
        }
      })
      .catch((err) => setError(apiError(err)))
      .finally(() => setLoading(false));
  };

  useEffect(load, [caseId]);

  const isOwner = data && user && data.assignedToId === user.id;
  const status = data?.status;
  const report = data?.report;
  const reportSubmitted = !!report;
  const canEditReport =
    status === 'ASSIGNED' || status === 'IN_PROGRESS' || status === 'REJECTED';
  const canStart = status === 'ASSIGNED' || status === 'REJECTED';

  const runAction = async (fn) => {
    setActing(true);
    setActionError('');
    try {
      const res = await fn();
      setData(res.data);
    } catch (err) {
      setActionError(apiError(err));
    } finally {
      setActing(false);
    }
  };

  if (loading) {
    return (
      <div className="fc-loading">
        <CircularProgress />
      </div>
    );
  }

  if (error) {
    return (
      <Alert severity="error" className="fc-alert">
        {error}
      </Alert>
    );
  }

  if (!data) return null;

  return (
    <Box className="fc-page">
      <div className="fc-page-header">
        <div>
          <div className="fc-toolbar" style={{ marginBottom: 4 }}>
            <Button
              size="small"
              startIcon={<ArrowBackIcon />}
              component={RouterLink}
              to="/cases"
            >
              Back to cases
            </Button>
            {user?.role === 'ADMIN' && <span className="adm-badge">ADMIN</span>}
          </div>
          <h2 className="fc-page-title">
            Case #{data.id} — Provider {data.providerId}
          </h2>
          <p className="fc-page-subtitle">
            <CaseStatusBadge status={data.status} />{' '}
            <RiskChip level={data.riskLevel} />{' '}
            <RouterLink className="fc-link" to={`/analysis/${data.analysisId}`}>
              Analysis {data.analysisId}
            </RouterLink>
          </p>
        </div>
      </div>

      {actionError && (
        <Alert severity="error" className="fc-alert">
          {actionError}
        </Alert>
      )}

      <div className="fc-card">
        <div className="fc-card-body">
          <h3 className="fc-section-title">Provider Risk Snapshot</h3>
          <div className="fc-detail-grid">
            <div>
              <div className="fc-field-label">Risk Score</div>
              <div className="fc-field-value">
                {data.riskScore != null ? data.riskScore.toFixed(2) : '-'}
              </div>
            </div>
            <div>
              <div className="fc-field-label">Fraud Probability</div>
              <div className="fc-field-value">
                {data.fraudProbability != null ? data.fraudProbability.toFixed(4) : '-'}
              </div>
            </div>
            <div>
              <div className="fc-field-label">Prediction</div>
              <div className="fc-field-value">{data.prediction || '-'}</div>
            </div>
            <div>
              <div className="fc-field-label">Risk Level</div>
              <div className="fc-field-value">
                <RiskChip level={data.riskLevel} />
              </div>
            </div>
            <div>
              <div className="fc-field-label">Assigned By</div>
              <div className="fc-field-value">{data.assignedByName}</div>
            </div>
            <div>
              <div className="fc-field-label">Assigned To</div>
              <div className="fc-field-value">{data.assignedToName}</div>
            </div>
            <div>
              <div className="fc-field-label">Assigned At</div>
              <div className="fc-field-value">{fmt(data.assignedAt)}</div>
            </div>
            <div>
              <div className="fc-field-label">Completed At</div>
              <div className="fc-field-value">{fmt(data.completedAt)}</div>
            </div>
          </div>
        </div>
      </div>

      <div className="fc-card">
        <div className="fc-card-body">
          <h3 className="fc-section-title">Provider Metrics — True Values</h3>
          {(data.shapFactors || []).length === 0 ? (
            <div className="fc-empty">No metric values available for this provider.</div>
          ) : (
            <div className="fc-detail-grid">
              {(data.shapFactors || []).map((f) => {
                const info = metricInfo(f.Feature);
                return (
                  <div key={f.Feature}>
                    <div className="fc-field-label">{info.label}</div>
                    <div className="fc-field-value">{fmtMetric(f.Feature_Value, info.format)}</div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      <div className="fc-card">
        <div className="fc-card-body">
          <h3 className="fc-section-title">Why this provider was flagged — Top Contributing Factors (SHAP)</h3>
          {(data.shapFactors || []).length === 0 ? (
            <div className="fc-empty">
              No SHAP factors available for this provider. SHAP explanations are generated only for the
              highest-risk provider of an analysis run.
            </div>
          ) : (
            <Box>
              <ResponsiveContainer width="100%" height={300}>
                <BarChart
                  data={(data.shapFactors || []).map((f) => ({
                    feature: f.Feature,
                    value: f.SHAP_Value
                  }))}
                  layout="vertical"
                  margin={{ left: 12, right: 24, top: 8, bottom: 8 }}
                >
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis type="number" />
                  <YAxis type="category" dataKey="feature" width={190} />
                  <Tooltip />
                  <Bar dataKey="value" name="SHAP value">
                    {(data.shapFactors || []).map((f, i) => (
                      <Cell key={i} fill={(f.SHAP_Value || 0) >= 0 ? '#d32f2f' : '#2e7d32'} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
              <TableContainer sx={{ mt: 2 }}>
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
                    {(data.shapFactors || []).map((f, i) => (
                      <TableRow key={i} hover>
                        <TableCell>{f.Feature}</TableCell>
                        <TableCell align="right">
                          {typeof f.Feature_Value === 'number' ? f.Feature_Value.toFixed(4) : f.Feature_Value}
                        </TableCell>
                        <TableCell align="right">{(f.SHAP_Value || 0).toFixed(4)}</TableCell>
                        <TableCell>{f.Impact}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            </Box>
          )}
        </div>
      </div>

      {isOwner && canStart && (
        <div className="fc-card">
          <div className="fc-card-body">
            <Button
              variant="contained"
              startIcon={<PlayArrowIcon />}
              onClick={() => runAction(() => casesApi.startCase(data.id))}
              disabled={acting}
            >
              Start Investigation
            </Button>
          </div>
        </div>
      )}

      {isOwner && (
        <div className="fc-card">
          <div className="fc-card-body">
            <h3 className="fc-section-title">Investigation Notes</h3>
            {(data.notes || []).length === 0 ? (
              <div className="fc-empty">No notes yet.</div>
            ) : (
              <div className="ins-notes-list">
                {(data.notes || []).map((n) => (
                  <div key={n.id} className="ins-note-item">
                    <div className="ins-note-meta">
                      <span className="ins-note-author">{n.authorName}</span>
                      <span className="ins-note-date">{fmt(n.createdAt)}</span>
                    </div>
                    <p className="ins-note-content">{n.content}</p>
                  </div>
                ))}
              </div>
            )}
            {status !== 'APPROVED' && (
              <div className="ins-note-form">
                <TextField
                  label="Add a note"
                  fullWidth
                  multiline
                  minRows={2}
                  value={noteText}
                  onChange={(e) => setNoteText(e.target.value)}
                />
                <div className="fc-toolbar fc-right">
                  <Button
                    variant="contained"
                    onClick={() =>
                      runAction(async () => {
                        const res = await casesApi.addNote(data.id, noteText);
                        setNoteText('');
                        return res;
                      })
                    }
                    disabled={acting || !noteText.trim()}
                  >
                    Add Note
                  </Button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {isOwner && (
        <div className="fc-card">
          <div className="fc-card-body">
            <h3 className="fc-section-title">Investigation Report</h3>

            {status === 'SUBMITTED' && (
              <Alert severity="info" className="fc-alert">
                Your report has been submitted and is awaiting manager review.
              </Alert>
            )}

            {status === 'REJECTED' && (
              <Alert severity="warning" className="fc-alert">
                The report was rejected. See the review comment below, revise and resubmit.
              </Alert>
            )}

            {reportSubmitted && (
              <div className="ins-report-block">
                <p className="ins-report-title">
                  Submitted by {report.submittedByName} on {fmt(report.submittedAt)}
                </p>
                <p className="ins-report-title">Summary</p>
                <p className="ins-report-text">{report.summary}</p>
                {report.findings && (
                  <>
                    <p className="ins-report-title">Findings</p>
                    <p className="ins-report-text">{report.findings}</p>
                  </>
                )}
                {report.recommendation && (
                  <>
                    <p className="ins-report-title">Recommendation</p>
                    <p className="ins-report-text">{report.recommendation}</p>
                  </>
                )}
                {report.reviewComment && (
                  <>
                    <p className="ins-report-title">Review Comment ({report.decision})</p>
                    <p className="ins-report-text">{report.reviewComment}</p>
                    {report.reviewedByName && (
                      <p className="fc-muted">Reviewed by {report.reviewedByName} on {fmt(report.reviewedAt)}</p>
                    )}
                  </>
                )}
              </div>
            )}

            {canEditReport && (
              <div>
                {status === 'REJECTED' && (
                  <div className="review-rejected-note">
                    Revise the report below and resubmit for review.
                  </div>
                )}
                <TextField
                  label="Summary"
                  fullWidth
                  multiline
                  minRows={3}
                  margin="normal"
                  value={reportForm.summary}
                  onChange={(e) => setReportForm({ ...reportForm, summary: e.target.value })}
                />
                <TextField
                  label="Findings"
                  fullWidth
                  multiline
                  minRows={3}
                  margin="normal"
                  value={reportForm.findings}
                  onChange={(e) => setReportForm({ ...reportForm, findings: e.target.value })}
                />
                <TextField
                  label="Recommendation"
                  fullWidth
                  multiline
                  minRows={2}
                  margin="normal"
                  value={reportForm.recommendation}
                  onChange={(e) => setReportForm({ ...reportForm, recommendation: e.target.value })}
                />
                <div className="fc-toolbar fc-right" style={{ marginTop: 12 }}>
                  <Button
                    variant="contained"
                    startIcon={<SendIcon />}
                    onClick={() => runAction(() => casesApi.submitReport(data.id, reportForm))}
                    disabled={acting || !reportForm.summary.trim()}
                  >
                    {status === 'REJECTED' ? 'Resubmit Report' : 'Submit Report'}
                  </Button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {canManage && (
        <div className="fc-card">
          <div className="fc-card-body">
            <h3 className="fc-section-title">Manager Review</h3>
            {!reportSubmitted ? (
              <div className="fc-empty">No report has been submitted yet.</div>
            ) : (
              <div className="review-panel">
                <p className="ins-report-title">Summary</p>
                <p className="ins-report-text">{report.summary}</p>
                {report.findings && (
                  <>
                    <p className="ins-report-title">Findings</p>
                    <p className="ins-report-text">{report.findings}</p>
                  </>
                )}
                {report.recommendation && (
                  <>
                    <p className="ins-report-title">Recommendation</p>
                    <p className="ins-report-text">{report.recommendation}</p>
                  </>
                )}
                <p className="fc-muted">
                  Submitted by {report.submittedByName} on {fmt(report.submittedAt)}
                </p>

                {status === 'SUBMITTED' ? (
                  <div className="review-actions">
                    <TextField
                      label="Review comment (required to reject)"
                      fullWidth
                      multiline
                      minRows={2}
                      value={reviewComment}
                      onChange={(e) => setReviewComment(e.target.value)}
                    />
                    <Button
                      variant="contained"
                      color="success"
                      startIcon={<CheckIcon />}
                      onClick={() => runAction(() => casesApi.approveCase(data.id, reviewComment))}
                      disabled={acting}
                    >
                      Approve
                    </Button>
                    <Button
                      variant="contained"
                      color="error"
                      startIcon={<CloseIcon />}
                      onClick={() => runAction(() => casesApi.rejectCase(data.id, reviewComment))}
                      disabled={acting || !reviewComment.trim()}
                    >
                      Reject
                    </Button>
                  </div>
                ) : (
                  <div className="review-comment-box">
                    <p className="ins-report-title">Decision: {report.decision}</p>
                    {report.reviewComment && (
                      <p className="review-comment-text">{report.reviewComment}</p>
                    )}
                    {report.reviewedByName && (
                      <p className="fc-muted" style={{ marginTop: 8 }}>
                        Reviewed by {report.reviewedByName} on {fmt(report.reviewedAt)}
                      </p>
                    )}
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      )}
    </Box>
  );
}
