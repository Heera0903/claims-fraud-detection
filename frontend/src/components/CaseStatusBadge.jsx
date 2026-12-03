import '../styles/common/cases.css';

const LABELS = {
  ASSIGNED: 'Assigned',
  IN_PROGRESS: 'In Progress',
  SUBMITTED: 'Submitted',
  APPROVED: 'Approved',
  REJECTED: 'Rejected'
};

export default function CaseStatusBadge({ status }) {
  const normalized = String(status || '').toUpperCase();
  const key = normalized === 'IN_PROGRESS' ? 'in_progress' : normalized.toLowerCase();
  return <span className={`fc-status fc-status--${key}`}>{LABELS[normalized] || status}</span>;
}
