import { Card, CardContent, Typography, Box } from '@mui/material';

export default function StatCard({ title, value, sub, icon, color = '#06B6D4' }) {
  return (
    <Card className="gsc-card">
      <CardContent sx={{ p: '20px !important', '&:last-child': { pb: '20px !important' } }}>
        <Box display="flex" alignItems="flex-start" justifyContent="space-between" gap={2}>
          <Box sx={{ minWidth: 0, flex: 1 }}>
            <Typography
              sx={{
                fontSize: '0.6875rem',
                fontWeight: 600,
                letterSpacing: '0.05em',
                textTransform: 'uppercase',
                color: 'var(--text-muted)',
                mb: 1
              }}
            >
              {title}
            </Typography>
            <Typography
              sx={{
                fontSize: '1.75rem',
                fontWeight: 700,
                letterSpacing: '-0.02em',
                color: 'var(--text-primary)',
                lineHeight: 1.1,
                mb: sub ? 0.5 : 0
              }}
            >
              {value}
            </Typography>
            {sub && (
              <Typography sx={{ fontSize: '0.6875rem', color: 'var(--text-dim)' }}>
                {sub}
              </Typography>
            )}
          </Box>
          {icon && (
            <Box
              sx={{
                width: 40,
                height: 40,
                borderRadius: '50%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                backgroundColor: `${color}15`,
                color: color,
                flexShrink: 0,
                '& .MuiSvgIcon-root': {
                  fontSize: '1.2rem'
                }
              }}
            >
              {icon}
            </Box>
          )}
        </Box>
      </CardContent>
    </Card>
  );
}
