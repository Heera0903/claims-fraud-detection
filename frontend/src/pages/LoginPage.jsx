import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  IconButton,
  InputAdornment,
  Paper,
  Stack,
  TextField,
  Typography
} from '@mui/material';
import ArrowForwardIcon from '@mui/icons-material/ArrowForward';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline';
import LockOutlinedIcon from '@mui/icons-material/LockOutlined';
import PersonOutlineIcon from '@mui/icons-material/PersonOutline';
import ShieldIcon from '@mui/icons-material/Shield';
import VisibilityIcon from '@mui/icons-material/Visibility';
import VisibilityOffIcon from '@mui/icons-material/VisibilityOff';
import FraudIllustration from '../assets/FraudIllustration';
import { useAuth } from '../auth/AuthContext';
import { apiError } from '../api/client';

const FEATURES = [
  'AI-powered provider risk scoring across every claim',
  'Explainable SHAP factors for every flagged provider',
  'Assign cases, track investigations and review reports'
];

const DEMO_ACCOUNTS = [
  { role: 'Admin', username: 'admin', password: 'admin123' },
  { role: 'Manager', username: 'manager', password: 'manager123' },
  { role: 'Investigator', username: 'investigator', password: 'investigator123' }
];

function BrandTile({ size = 44 }) {
  return (
    <Box
      sx={{
        width: size,
        height: size,
        borderRadius: size / 3,
        background: 'linear-gradient(135deg, #6366f1, #a855f7)',
        color: '#fff',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 6px 16px rgba(124, 58, 237, 0.45)'
      }}
    >
      <ShieldIcon sx={{ fontSize: size * 0.55 }} />
    </Box>
  );
}

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(username, password);
      navigate('/', { replace: true });
    } catch (err) {
      setError(apiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', bgcolor: '#f8fafd' }}>
      {/* Branding panel */}
      <Box
        sx={{
          display: { xs: 'none', md: 'flex' },
          flex: '1 1 55%',
          position: 'relative',
          overflow: 'hidden',
          flexDirection: 'column',
          justifyContent: 'center',
          p: 7,
          color: '#fff',
          background: 'linear-gradient(140deg, #17134b 0%, #4f46e5 48%, #9333ea 115%)'
        }}
      >
        {/* decorative blobs */}
        <Box sx={{ position: 'absolute', width: 420, height: 420, borderRadius: '50%', background: 'rgba(255,255,255,0.07)', top: -110, right: -80 }} />
        <Box sx={{ position: 'absolute', width: 300, height: 300, borderRadius: '50%', background: 'rgba(255,255,255,0.06)', bottom: -70, left: -40 }} />
        <Box sx={{ position: 'absolute', width: 180, height: 180, borderRadius: '50%', background: 'rgba(255,255,255,0.05)', top: '42%', left: '58%' }} />

        <Box sx={{ position: 'relative' }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 5 }}>
            <BrandTile />
            <Typography variant="h5" sx={{ fontWeight: 800, letterSpacing: '-0.01em' ,              color: 'rgba(255,255,255,0.85)',
}}>
              ClaimGuard
              
            </Typography>
          </Box>

          <Typography
            variant="h3"
            sx={{
              fontWeight: 800,
              letterSpacing: '-0.02em',
              lineHeight: 1.15,
              mb: 2,
              fontSize: { md: '2.3rem', lg: '2.9rem' }
            }}
          >
            Detect healthcare fraud before it spreads.
          </Typography>
          <Typography
            sx={{
              color: 'rgba(255,255,255,0.85)',
              maxWidth: 500,
              mb: 5,
              fontSize: '1.05rem',
              lineHeight: 1.65
            }}
          >
            ML-powered provider risk scoring, explainable AI, and an end-to-end investigation
            workflow for your claims data.
          </Typography>

          <Stack spacing={1.5} sx={{ mb: 4 }}>
            {FEATURES.map((f) => (
              <Box key={f} sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                <CheckCircleOutlineIcon sx={{ color: '#c4b5fd' }} />
                <Typography sx={{ color: 'rgba(255,255,255,0.92)' }}>{f}</Typography>
              </Box>
            ))}
          </Stack>

          <Box
            sx={{
              maxWidth: 340,
              borderRadius: 4,
              border: '1px solid rgba(255,255,255,0.18)',
              background: 'rgba(255,255,255,0.06)',
              boxShadow: '0 24px 60px rgba(0, 0, 0, 0.25)',
              p: 2.5,
              mb: 4
            }}
          >
            <FraudIllustration />
          </Box>

          <Box sx={{ display: 'flex', alignItems: 'baseline', gap: 1.5 }}>
            <Typography variant="h4" sx={{ fontWeight: 800 }}>6,700+</Typography>
            <Typography variant="body2" sx={{ color: 'rgba(255,255,255,0.75)' }}>
              Providers scored per run
            </Typography>
          </Box>
        </Box>
      </Box>

      {/* Form panel */}
      <Box
        sx={{
          flex: '1 1 45%',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          p: { xs: 2, sm: 4 }
        }}
      >
        <Paper
          sx={{
            width: '100%',
            maxWidth: 430,
            p: { xs: 3, sm: 4.5 },
            borderRadius: 4,
            border: '1px solid #e5e9f2',
            boxShadow: '0 24px 60px rgba(16, 24, 40, 0.14)'
          }}
        >
          <Box sx={{ display: { xs: 'flex', md: 'none' }, alignItems: 'center', gap: 1.5, mb: 3.5, justifyContent: 'center' }}>
            <BrandTile size={38} />
            <Typography variant="h6" sx={{ fontWeight: 800, color: 'primary.main' }}>
              FraudGuard
            </Typography>
          </Box>

          <Typography variant="h5" sx={{ fontWeight: 800, mb: 0.5 }}>
            Welcome back
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
            Sign in to your ClaimGuard account.
          </Typography>

          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

          <Box component="form" onSubmit={handleSubmit}>
            <TextField
              label="Username"
              fullWidth
              margin="dense"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoFocus
              required
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start">
                    <PersonOutlineIcon sx={{ color: 'text.secondary' }} />
                  </InputAdornment>
                )
              }}
            />
            <TextField
              label="Password"
              type={showPassword ? 'text' : 'password'}
              fullWidth
              margin="dense"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start">
                    <LockOutlinedIcon sx={{ color: 'text.secondary' }} />
                  </InputAdornment>
                ),
                endAdornment: (
                  <InputAdornment position="end">
                    <IconButton
                      edge="end"
                      onClick={() => setShowPassword((v) => !v)}
                      aria-label="Toggle password visibility"
                    >
                      {showPassword ? <VisibilityOffIcon fontSize="small" /> : <VisibilityIcon fontSize="small" />}
                    </IconButton>
                  </InputAdornment>
                )
              }}
            />
            <Button
              type="submit"
              variant="contained"
              fullWidth
              size="large"
              disabled={loading}
              endIcon={!loading && <ArrowForwardIcon />}
              sx={{ mt: 3, py: 1.3, fontSize: '0.95rem' }}
            >
              {loading ? <CircularProgress size={24} color="inherit" /> : 'Sign In'}
            </Button>
          </Box>

          <Box sx={{ mt: 3.5 }}>
            <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mb: 1 }}>
              Demo accounts — click to autofill
            </Typography>
            <Stack spacing={1}>
              {DEMO_ACCOUNTS.map((d) => (
                <Chip
                  key={d.role}
                  label={`${d.role}  ·  ${d.username} / ${d.password}`}
                  variant="outlined"
                  onClick={() => {
                    setUsername(d.username);
                    setPassword(d.password);
                    setError('');
                  }}
                  sx={{ justifyContent: 'flex-start', '& .MuiChip-label': { flexGrow: 1 } }}
                />
              ))}
            </Stack>
          </Box>
        </Paper>
      </Box>
    </Box>
  );
}
