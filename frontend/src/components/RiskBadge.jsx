import { Chip } from '@mui/material';
import { riskColors, riskBg } from '../theme';

export default function RiskBadge({ level, label }) {
  const text = label || level;
  const color = riskColors[level] || '#64748B';
  const bg = riskBg[level] || 'rgba(100, 116, 139, 0.12)';
  return (
    <Chip
      size="small"
      label={text}
      sx={{
        color,
        bgcolor: bg,
        fontWeight: 600,
        fontSize: '0.6875rem',
        height: 22,
        border: `1px solid ${color}25`
      }}
    />
  );
}
