import { createTheme } from '@mui/material/styles';

const darkPalette = {
  mode: 'dark',
  primary: { main: '#06B6D4', light: '#22D3EE', dark: '#0891B2' },
  secondary: { main: '#3B82F6' },
  background: { default: '#0B101D', paper: '#131B2E' },
  success: { main: '#10B981' },
  warning: { main: '#F59E0B' },
  error: { main: '#EF4444' },
  text: { primary: '#F1F5F9', secondary: '#94A3B8' },
  divider: 'rgba(255, 255, 255, 0.08)'
};

const lightPalette = {
  mode: 'light',
  primary: { main: '#4F46E5', light: '#6366F1', dark: '#4338CA' },
  secondary: { main: '#3B82F6' },
  background: { default: '#F1F5F9', paper: '#FFFFFF' },
  success: { main: '#10B981' },
  warning: { main: '#F59E0B' },
  error: { main: '#EF4444' },
  text: { primary: '#0F172A', secondary: '#475569' },
  divider: 'rgba(0, 0, 0, 0.08)'
};

function getTypography(palette) {
  const isDark = palette.mode === 'dark';
  return {
    fontFamily: [
      'Inter',
      '-apple-system',
      'BlinkMacSystemFont',
      'Segoe UI',
      'Roboto',
      'sans-serif'
    ].join(','),
    h4: {
      fontWeight: 700,
      fontSize: '1.75rem',
      letterSpacing: '-0.02em',
      color: isDark ? '#F1F5F9' : '#0F172A'
    },
    h5: {
      fontWeight: 700,
      fontSize: '1.25rem',
      letterSpacing: '-0.01em',
      color: isDark ? '#F1F5F9' : '#0F172A'
    },
    h6: {
      fontWeight: 600,
      fontSize: '1rem',
      color: isDark ? '#F1F5F9' : '#0F172A'
    },
    subtitle1: {
      fontSize: '0.9375rem',
      fontWeight: 500,
      color: isDark ? '#F1F5F9' : '#0F172A'
    },
    body1: {
      fontSize: '0.875rem',
      color: isDark ? '#CBD5E1' : '#334155'
    },
    body2: {
      fontSize: '0.8125rem',
      color: isDark ? '#94A3B8' : '#64748B'
    },
    caption: {
      fontSize: '0.75rem',
      color: isDark ? '#64748B' : '#94A3B8'
    },
    overline: {
      fontSize: '0.6875rem',
      fontWeight: 600,
      letterSpacing: '0.06em',
      textTransform: 'uppercase',
      color: isDark ? '#64748B' : '#94A3B8'
    }
  };
}

function getComponents(palette) {
  const isDark = palette.mode === 'dark';
  const accent = isDark ? '#06B6D4' : '#4F46E5';
  const accentLight = isDark ? '#22D3EE' : '#6366F1';
  const accentBg = isDark ? 'rgba(6, 182, 212, ' : 'rgba(79, 70, 229, ';
  const border = isDark ? 'rgba(255, 255, 255, 0.08)' : 'rgba(0, 0, 0, 0.08)';
  const borderHover = isDark ? 'rgba(255, 255, 255, 0.25)' : 'rgba(0, 0, 0, 0.2)';
  const hoverBg = isDark ? 'rgba(255, 255, 255, 0.05)' : 'rgba(0, 0, 0, 0.04)';
  const subtleBg = isDark ? 'rgba(255, 255, 255, 0.03)' : 'rgba(0, 0, 0, 0.02)';
  const cardBg = isDark ? '#131B2E' : '#FFFFFF';
  const bodyBg = isDark ? '#0B101D' : '#F1F5F9';
  const sidebarBg = isDark ? '#0A0E1A' : '#FFFFFF';
  const textPrimary = isDark ? '#F1F5F9' : '#0F172A';
  const textSecondary = isDark ? '#CBD5E1' : '#334155';
  const textMuted = isDark ? '#64748B' : '#94A3B8';
  const paperBg = isDark ? '#131B2E' : '#FFFFFF';
  const tooltipBg = isDark ? '#1E293B' : '#0F172A';
  const chipBg = isDark ? 'rgba(255, 255, 255, 0.03)' : 'rgba(0, 0, 0, 0.04)';

  return {
    MuiCssBaseline: {
      styleOverrides: {
        body: {
          backgroundColor: bodyBg,
          WebkitFontSmoothing: 'antialiased',
          MozOsxFontSmoothing: 'grayscale'
        }
      }
    },
    MuiCard: {
      styleOverrides: {
        root: {
          backgroundColor: cardBg,
          boxShadow: isDark ? 'none' : '0 1px 3px rgba(0,0,0,0.06)',
          border: `1px solid ${border}`,
          borderRadius: 10,
          backdropFilter: isDark ? 'blur(12px)' : 'none',
          transition: 'border-color 0.15s ease'
        }
      }
    },
    MuiPaper: {
      styleOverrides: {
        root: {
          backgroundImage: 'none',
          backgroundColor: paperBg
        }
      }
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: {
        root: {
          textTransform: 'none',
          fontWeight: 600,
          borderRadius: 8,
          fontSize: '0.8125rem',
          paddingLeft: 16,
          paddingRight: 16,
          paddingTop: 8,
          paddingBottom: 8
        },
        sizeSmall: { paddingLeft: 12, paddingRight: 12, fontSize: '0.75rem' },
        containedPrimary: {
          backgroundColor: accent,
          color: '#FFFFFF',
          '&:hover': { backgroundColor: accentLight }
        }
      }
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: { borderRadius: 8, fontSize: '0.875rem', color: textSecondary },
        notchedOutline: { borderColor: border },
        '&:hover .MuiOutlinedInput-notchedOutline': { borderColor: borderHover },
        '&.Mui-focused .MuiOutlinedInput-notchedOutline': { borderColor: accent, borderWidth: 1.5 }
      }
    },
    MuiInputLabel: {
      styleOverrides: { root: { fontSize: '0.8125rem', fontWeight: 500, color: textMuted } }
    },
    MuiTableCell: {
      styleOverrides: {
        root: {
          borderColor: isDark ? 'rgba(255, 255, 255, 0.06)' : 'rgba(0, 0, 0, 0.06)',
          fontSize: '0.8125rem',
          padding: '10px 16px',
          color: textSecondary
        },
        head: {
          fontWeight: 600,
          color: textMuted,
          backgroundColor: subtleBg,
          fontSize: '0.6875rem',
          letterSpacing: '0.04em',
          textTransform: 'uppercase',
          borderBottom: `1px solid ${border}`
        }
      }
    },
    MuiTableRow: {
      styleOverrides: {
        root: {
          '&:last-child td': { borderBottom: 'none' },
          '&:hover': { backgroundColor: hoverBg }
        }
      }
    },
    MuiDialogTitle: {
      styleOverrides: { root: { fontWeight: 700, fontSize: '1.125rem', color: textPrimary } }
    },
    MuiChip: {
      styleOverrides: {
        root: { fontWeight: 600, fontSize: '0.6875rem', borderRadius: 6 },
        sizeSmall: { height: 22 }
      }
    },
    MuiListItemButton: {
      styleOverrides: {
        root: {
          borderRadius: 8,
          margin: '1px 8px',
          minHeight: 40,
          padding: '4px 12px',
          fontSize: '0.8125rem',
          '&.Mui-selected': {
            backgroundColor: `${accentBg}0.12)`,
            color: accentLight,
            fontWeight: 600,
            '&:hover': { backgroundColor: `${accentBg}0.18)` }
          },
          '&:hover': { backgroundColor: hoverBg }
        }
      }
    },
    MuiListItemIcon: {
      styleOverrides: {
        root: { color: 'inherit', minWidth: 32, '& .MuiSvgIcon-root': { fontSize: '1.125rem' } }
      }
    },
    MuiListItemText: {
      styleOverrides: { primary: { fontSize: '0.8125rem', fontWeight: 500, color: 'inherit' } }
    },
    MuiTooltip: {
      styleOverrides: {
        tooltip: {
          borderRadius: 6,
          fontSize: '0.75rem',
          backgroundColor: tooltipBg,
          border: `1px solid ${border}`,
          padding: '6px 10px'
        }
      }
    },
    MuiAlert: {
      styleOverrides: {
        root: { borderRadius: 8, fontSize: '0.8125rem' },
        standardInfo: { backgroundColor: `${accentBg}0.08)`, color: accentLight, border: `1px solid ${accentBg}0.2)` },
        standardError: { backgroundColor: 'rgba(239, 68, 68, 0.08)', color: isDark ? '#FCA5A5' : '#DC2626', border: '1px solid rgba(239, 68, 68, 0.2)' },
        standardWarning: { backgroundColor: 'rgba(245, 158, 11, 0.08)', color: isDark ? '#FCD34D' : '#D97706', border: '1px solid rgba(245, 158, 11, 0.2)' },
        standardSuccess: { backgroundColor: 'rgba(16, 185, 129, 0.08)', color: isDark ? '#6EE7B7' : '#059669', border: '1px solid rgba(16, 185, 129, 0.2)' }
      }
    },
    MuiTab: {
      styleOverrides: { root: { textTransform: 'none', fontWeight: 600, fontSize: '0.8125rem', minHeight: 40, color: textMuted } }
    },
    MuiTabs: {
      styleOverrides: { indicator: { height: 2, borderRadius: 1, backgroundColor: accent } }
    },
    MuiDialog: {
      styleOverrides: {
        paper: { borderRadius: 12, border: `1px solid ${border}`, backgroundColor: cardBg }
      }
    },
    MuiLinearProgress: {
      styleOverrides: { root: { borderRadius: 4, backgroundColor: border } }
    },
    MuiMenu: {
      styleOverrides: {
        paper: {
          backgroundColor: paperBg,
          border: `1px solid ${border}`,
          borderRadius: 10,
          boxShadow: isDark ? '0 8px 32px rgba(0, 0, 0, 0.4)' : '0 8px 32px rgba(0, 0, 0, 0.12)'
        }
      }
    },
    MuiMenuItem: {
      styleOverrides: {
        root: { color: textSecondary, '&:hover': { backgroundColor: hoverBg } }
      }
    },
    MuiDrawer: {
      styleOverrides: { paper: { backgroundColor: sidebarBg } }
    }
  };
}

export function getTheme(mode) {
  const palette = mode === 'dark' ? darkPalette : lightPalette;
  return createTheme({
    palette,
    shape: { borderRadius: 10 },
    typography: getTypography(palette),
    components: getComponents(palette)
  });
}

export const theme = getTheme('dark');

export const riskColors = {
  LOW: '#10B981',
  MEDIUM: '#F59E0B',
  HIGH: '#EF4444'
};

export const riskBg = {
  LOW: 'rgba(16, 185, 129, 0.12)',
  MEDIUM: 'rgba(245, 158, 11, 0.12)',
  HIGH: 'rgba(239, 68, 68, 0.12)'
};
