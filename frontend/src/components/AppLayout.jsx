import { useEffect, useState } from 'react';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import {
  AppBar,
  Toolbar,
  IconButton,
  Typography,
  Box,
  Drawer,
  List,
  ListItem,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Avatar,
  Badge,
  Button,
  Menu,
  MenuItem,
  Popover,
  Tooltip,
  useMediaQuery,
  Divider
} from '@mui/material';
import { useTheme } from '@mui/material/styles';
import MenuIcon from '@mui/icons-material/Menu';
import DashboardIcon from '@mui/icons-material/Dashboard';
import ScienceIcon from '@mui/icons-material/Science';
import PeopleIcon from '@mui/icons-material/People';
import MapIcon from '@mui/icons-material/Map';
import DescriptionIcon from '@mui/icons-material/Description';
import HistoryIcon from '@mui/icons-material/History';
import AdminPanelSettingsIcon from '@mui/icons-material/AdminPanelSettings';
import AssignmentIndIcon from '@mui/icons-material/AssignmentInd';
import GroupIcon from '@mui/icons-material/Group';
import NotificationsIcon from '@mui/icons-material/Notifications';
import LogoutIcon from '@mui/icons-material/Logout';
import ShieldIcon from '@mui/icons-material/Shield';
import AutoAwesomeIcon from '@mui/icons-material/AutoAwesome';
import PlayCircleOutlineIcon from '@mui/icons-material/PlayCircleOutline';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline';
import CancelIcon from '@mui/icons-material/Cancel';
import WarningAmberIcon from '@mui/icons-material/WarningAmber';
import DeleteIcon from '@mui/icons-material/Delete';
import KeyboardArrowDownIcon from '@mui/icons-material/KeyboardArrowDown';
import DarkModeIcon from '@mui/icons-material/DarkMode';
import LightModeIcon from '@mui/icons-material/LightMode';
import { useAuth } from '../auth/AuthContext';
import { useThemeMode } from '../contexts/ThemeContext';
import {
  listNotifications,
  unreadCount,
  markNotificationRead,
  markAllNotificationsRead
} from '../api/notifications';
import '../styles/common/notifications.css';

const DRAWER_WIDTH = 260;

const NOTIF_ICONS = {
  NEW_CASE_ASSIGNED: <AssignmentIndIcon fontSize="small" />,
  INVESTIGATION_STARTED: <PlayCircleOutlineIcon fontSize="small" />,
  NEW_REPORT_SUBMITTED: <DescriptionIcon fontSize="small" />,
  REPORT_APPROVED: <CheckCircleOutlineIcon fontSize="small" />,
  REPORT_REJECTED: <CancelIcon fontSize="small" />,
  HIGH_RISK_PROVIDER_DETECTED: <WarningAmberIcon fontSize="small" />,
  CASE_REMOVED: <DeleteIcon fontSize="small" />
};

function formatDate(value) {
  if (!value) return '';
  const diffMin = Math.floor((Date.now() - new Date(value).getTime()) / 60000);
  if (diffMin < 1) return 'Just now';
  if (diffMin < 60) return `${diffMin}m ago`;
  const hours = Math.floor(diffMin / 60);
  return hours < 24 ? `${hours}h ago` : new Date(value).toLocaleString();
}

function buildNavSections(user) {
  const overview = [
    { to: '/', label: 'Dashboard', icon: <DashboardIcon /> },
    { to: '/analysis', label: 'Fraud Analysis', icon: <ScienceIcon /> },
    { to: '/analysis/history', label: 'Analysis History', icon: <HistoryIcon /> }
  ];

  const analytics = [
    { to: '/providers', label: 'Providers', icon: <PeopleIcon /> },
    { to: '/geographic', label: 'Geographic Analytics', icon: <MapIcon /> },
    { to: '/reports', label: 'Reports', icon: <DescriptionIcon /> }
  ];

  const operations = [];
  if (user && (user.role === 'INVESTIGATOR' || user.role === 'MANAGER' || user.role === 'ADMIN')) {
    operations.push({ to: '/cases', label: 'Assigned Cases', icon: <AssignmentIndIcon /> });
  }
  if (user && (user.role === 'MANAGER' || user.role === 'ADMIN')) {
    operations.push({ to: '/team', label: 'Team', icon: <GroupIcon /> });
  }

  const administration = [];
  if (user && user.role === 'ADMIN') {
    administration.push({ to: '/users', label: 'User Management', icon: <AdminPanelSettingsIcon /> });
  }

  return [
    { label: 'Overview', items: overview },
    { label: 'Analytics', items: analytics },
    ...(operations.length > 0 ? [{ label: 'Operations', items: operations }] : []),
    ...(administration.length > 0 ? [{ label: 'Administration', items: administration }] : [])
  ];
}

export default function AppLayout() {
  const theme = useTheme();
  const isDesktop = useMediaQuery(theme.breakpoints.up('md'));
  const [mobileOpen, setMobileOpen] = useState(false);
  const [anchorEl, setAnchorEl] = useState(null);
  const [notifAnchor, setNotifAnchor] = useState(null);
  const [notifs, setNotifs] = useState([]);
  const [unread, setUnread] = useState(0);
  const [loadingNotifs, setLoadingNotifs] = useState(false);
  const { user, logout } = useAuth();
  const { mode, toggleMode } = useThemeMode();
  const navigate = useNavigate();
  const location = useLocation();

  const sections = buildNavSections(user);

  const loadNotifications = () => {
    setLoadingNotifs(true);
    Promise.all([listNotifications(50), unreadCount()])
      .then(([listRes, countRes]) => {
        setNotifs(listRes.data || []);
        setUnread(countRes.data?.count ?? 0);
      })
      .catch(() => {})
      .finally(() => setLoadingNotifs(false));
  };

  useEffect(() => {
    loadNotifications();
    const id = setInterval(loadNotifications, 30000);
    return () => clearInterval(id);
  }, []);

  const openNotifications = (event) => {
    setNotifAnchor(event.currentTarget);
    loadNotifications();
  };

  const markRead = (notification) => {
    if (notification.read) return;
    markNotificationRead(notification.id)
      .then(() => {
        setNotifs((list) =>
          list.map((n) => (n.id === notification.id ? { ...n, read: true } : n))
        );
        setUnread((count) => Math.max(0, count - 1));
      })
      .catch(() => {});
  };

  const markAllRead = () => {
    markAllNotificationsRead()
      .then(() => {
        setNotifs((list) => list.map((n) => ({ ...n, read: true })));
        setUnread(0);
      })
      .catch(() => {});
  };

  const isDark = theme.palette.mode === 'dark';
  const accent = isDark ? '#06B6D4' : '#4F46E5';
  const accentLight = isDark ? '#22D3EE' : '#6366F1';
  const accentBg18 = isDark ? 'rgba(6,182,212,0.18)' : 'rgba(79,70,229,0.18)';
  const accentBg02 = isDark ? 'rgba(6,182,212,0.02)' : 'rgba(79,70,229,0.02)';
  const accentBg25 = isDark ? 'rgba(6,182,212,0.25)' : 'rgba(79,70,229,0.25)';
  const accentBg05 = isDark ? 'rgba(6,182,212,0.05)' : 'rgba(79,70,229,0.05)';

  const drawerContent = (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%', bgcolor: 'background.paper' }}>
      {/* Brand */}
      <Box sx={{ px: 2.5, pt: 2.5, pb: 2, display: 'flex', alignItems: 'center', gap: 1.5 }}>
        <Box
          sx={{
            width: 36,
            height: 36,
            borderRadius: '8px',
            background: `linear-gradient(135deg, ${accent} 0%, ${accentLight} 100%)`,
            color: '#FFFFFF',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            flexShrink: 0,
            boxShadow: `0 4px 14px ${accentBg18.replace('0.18', '0.3')}`
          }}
        >
          <ShieldIcon sx={{ fontSize: 20, fontWeight: 700 }} />
        </Box>
        <Box>
          <Typography
            sx={{
              fontSize: '0.9375rem',
              fontWeight: 800,
              color: theme.palette.text.primary,
              letterSpacing: '0.04em',
              lineHeight: 1.1
            }}
          >
            CLAIMGUARD
          </Typography>
          <Typography
            sx={{
              fontSize: '0.6rem',
              color: theme.palette.text.secondary,
              fontWeight: 500,
              letterSpacing: '0.04em',
              mt: 0.25
            }}
          >
            Fraud Intelligence
          </Typography>
        </Box>
      </Box>

      <Divider sx={{ borderColor: theme.palette.divider, mx: 2 }} />

      {/* Nav sections */}
      <Box sx={{ flexGrow: 1, overflowY: 'auto', py: 2, px: 1 }}>
        {sections.map((section, sIdx) => (
          <Box key={section.label} sx={{ mb: sIdx < sections.length - 1 ? 2.5 : 0 }}>
            <Typography
              sx={{
                px: 1.5,
                mb: 0.75,
                fontSize: '0.6rem',
                fontWeight: 700,
                letterSpacing: '0.12em',
                textTransform: 'uppercase',
                color: theme.palette.text.secondary
              }}
            >
              {section.label}
            </Typography>
            <List disablePadding>
              {section.items.map((item) => {
                const selected =
                  location.pathname === item.to ||
                  (item.to !== '/' && location.pathname.startsWith(item.to));
                return (
                  <ListItem key={item.to + item.label} disablePadding sx={{ mb: '2px' }}>
                    <ListItemButton
                      selected={selected}
                      onClick={() => {
                        navigate(item.to);
                        setMobileOpen(false);
                      }}
                      sx={{
                        borderRadius: '8px',
                        mx: 0.5,
                        minHeight: 40,
                        px: 1.5,
                        color: selected ? accentLight : theme.palette.text.secondary,
                        ...(selected && {
                          background: `linear-gradient(90deg, ${accentBg18} 0%, ${accentBg02} 100%)`,
                          borderLeft: `2px solid ${accent}`,
                          ml: 0,
                          '&:hover': {
                            background: `linear-gradient(90deg, ${accentBg25} 0%, ${accentBg05} 100%)`
                          }
                        }),
                        ...(!selected && {
                          borderLeft: '2px solid transparent',
                          ml: 0,
                          '&:hover': {
                            bgcolor: theme.palette.mode === 'dark' ? 'rgba(255,255,255,0.04)' : 'rgba(0,0,0,0.04)',
                            color: theme.palette.text.primary
                          }
                        })
                      }}
                    >
                      <ListItemIcon
                        sx={{
                          color: 'inherit',
                          minWidth: 36,
                          '& .MuiSvgIcon-root': { fontSize: '1.15rem' }
                        }}
                      >
                        {item.icon}
                      </ListItemIcon>
                      <ListItemText
                        primary={item.label}
                        primaryTypographyProps={{
                          fontSize: '0.8125rem',
                          fontWeight: selected ? 600 : 450,
                          letterSpacing: '0.01em'
                        }}
                      />
                    </ListItemButton>
                  </ListItem>
                );
              })}
            </List>
          </Box>
        ))}
      </Box>

      {/* System status */}
      <Divider sx={{ borderColor: theme.palette.divider, mx: 2 }} />
      <Box sx={{ px: 2.5, py: 1.75 }}>
        <Box
          sx={{
            display: 'flex',
            alignItems: 'center',
            gap: 1.5,
            px: 1.5,
            py: 1,
            borderRadius: '8px',
            bgcolor: 'rgba(16, 185, 129, 0.06)'
          }}
        >
          <Box
            sx={{
              width: 7,
              height: 7,
              borderRadius: '50%',
              bgcolor: '#10B981',
              boxShadow: '0 0 8px rgba(16, 185, 129, 0.5)',
              flexShrink: 0,
              '@keyframes pulse': {
                '0%, 100%': { opacity: 1 },
                '50%': { opacity: 0.4 }
              },
              animation: 'pulse 2s ease-in-out infinite'
            }}
          />
          <Typography sx={{ fontSize: '0.6875rem', color: theme.palette.text.secondary, fontWeight: 500 }}>
            System Operational
          </Typography>
        </Box>
      </Box>
    </Box>
  );

  return (
    <Box sx={{ display: 'flex' }}>
      {/* Top Header */}
      <AppBar
        position="fixed"
        elevation={0}
        sx={{
          zIndex: (t) => t.zIndex.drawer + 1,
          bgcolor: theme.palette.mode === 'dark' ? 'rgba(11, 16, 29, 0.85)' : 'rgba(255, 255, 255, 0.85)',
          color: theme.palette.text.primary,
          borderBottom: `1px solid ${theme.palette.divider}`,
          backdropFilter: 'blur(12px)'
        }}
      >
        <Toolbar sx={{ minHeight: '56px !important', px: { xs: 2, md: 3 } }}>
          <IconButton
            edge="start"
            color="inherit"
            aria-label="menu"
            onClick={() => setMobileOpen((v) => !v)}
            sx={{ mr: 1.5, display: { md: 'none' } }}
          >
            <MenuIcon />
          </IconButton>

          <Box
            sx={{
              display: 'flex',
              alignItems: 'center',
              gap: 0.75,
              px: 1.25,
              py: 0.4,
              borderRadius: '6px',
              background: `linear-gradient(135deg, ${accentBg18.replace('0.18', '0.18')} 0%, ${isDark ? 'rgba(59,130,246,0.12)' : 'rgba(99,102,241,0.12)'} 100%)`,
              border: `1px solid ${accentBg18.replace('0.18', '0.25')}`,
              mr: 1.5
            }}
          >
            <ShieldIcon sx={{ fontSize: '0.9rem', color: accentLight }} />
            <Typography
              sx={{
                fontSize: '0.7rem',
                fontWeight: 800,
                letterSpacing: '0.08em',
                color: accentLight,
                lineHeight: 1
              }}
            >
              CLAIMGUARD
            </Typography>
          </Box>

          <Box sx={{ flexGrow: 1 }} />

          <Tooltip title={mode === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}>
            <IconButton
              onClick={toggleMode}
              size="small"
              sx={{
                mr: 1,
                color: theme.palette.text.secondary,
                '&:hover': { color: accentLight, bgcolor: accentBg18.replace('0.18', '0.1') }
              }}
            >
              {mode === 'dark' ? <LightModeIcon sx={{ fontSize: '1.15rem' }} /> : <DarkModeIcon sx={{ fontSize: '1.15rem' }} />}
            </IconButton>
          </Tooltip>

          <Tooltip title="Notifications">
            <IconButton
              className={`nb-bell${unread > 0 ? ' nb-bell--active' : ''}`}
              onClick={openNotifications}
              size="small"
              sx={{ mr: 1.5 }}
            >
              <Badge badgeContent={unread} color="error" variant="dot">
                <NotificationsIcon sx={{ fontSize: '1.2rem', color: theme.palette.text.secondary }} />
              </Badge>
            </IconButton>
          </Tooltip>

          <Box
            onClick={(e) => setAnchorEl(e.currentTarget)}
            sx={{
              display: 'flex',
              alignItems: 'center',
              gap: 1,
              cursor: 'pointer',
              px: 1.25,
              py: 0.5,
              borderRadius: '8px',
              border: `1px solid ${theme.palette.divider}`,
              transition: 'all 0.15s ease',
              '&:hover': { bgcolor: theme.palette.mode === 'dark' ? 'rgba(255,255,255,0.05)' : 'rgba(0,0,0,0.04)', borderColor: theme.palette.mode === 'dark' ? 'rgba(255,255,255,0.15)' : 'rgba(0,0,0,0.15)' }
            }}
          >
            <Avatar
              sx={{
                width: 28,
                height: 28,
                bgcolor: '#06B6D4',
                color: '#0B101D',
                fontSize: '0.7rem',
                fontWeight: 700
              }}
            >
              {user ? user.username.charAt(0).toUpperCase() : '?'}
            </Avatar>
            <Typography
              sx={{
                fontSize: '0.8125rem',
                fontWeight: 600,
                color: theme.palette.text.primary,
                display: { xs: 'none', sm: 'block' }
              }}
            >
              {user?.username || 'Admin'}
            </Typography>
            <KeyboardArrowDownIcon sx={{ fontSize: '1rem', color: theme.palette.text.secondary }} />
          </Box>

          <Menu
            anchorEl={anchorEl}
            open={!!anchorEl}
            onClose={() => setAnchorEl(null)}
            transformOrigin={{ horizontal: 'right', vertical: 'top' }}
            anchorOrigin={{ horizontal: 'right', vertical: 'bottom' }}
            PaperProps={{ sx: { mt: 1, minWidth: 200 } }}
          >
            <MenuItem disabled sx={{ opacity: 1 }}>
              <Box>
                <Typography variant="body2" sx={{             fontWeight: 600,
            fontSize: '0.8125rem', color: theme.palette.text.primary }}>
                  {user?.username}
                </Typography>
                <Typography variant="caption" sx={{ color: '#64748B' }}>
                  {user?.role}
                </Typography>
              </Box>
            </MenuItem>
            <Divider sx={{ my: 0.5, borderColor: theme.palette.divider }} />
            <MenuItem
              onClick={() => {
                setAnchorEl(null);
                logout();
                navigate('/login');
              }}
              sx={{ fontSize: '0.8125rem', gap: 1, color: '#EF4444' }}
            >
              <ListItemIcon>
                <LogoutIcon fontSize="small" sx={{ color: '#EF4444' }} />
              </ListItemIcon>
              Sign out
            </MenuItem>
          </Menu>

          <Popover
            open={!!notifAnchor}
            anchorEl={notifAnchor}
            onClose={() => setNotifAnchor(null)}
            anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
            transformOrigin={{ vertical: 'top', horizontal: 'right' }}
          >
            <div className="nb-panel">
              <div className="nb-header">
                <span className="nb-title">Notifications</span>
                {unread > 0 && (
                  <Button size="small" onClick={markAllRead} sx={{ fontSize: '0.75rem', color: '#06B6D4' }}>
                    Mark all read
                  </Button>
                )}
              </div>
              <div className="nb-list">
                {loadingNotifs ? (
                  <div className="nb-empty">Loading...</div>
                ) : notifs.length === 0 ? (
                  <div className="nb-empty">No notifications yet</div>
                ) : (
                  notifs.map((n) => (
                    <div
                      key={n.id}
                      className={`nb-item${n.read ? '' : ' nb-item--unread'}`}
                      onClick={() => markRead(n)}
                    >
                      <span className="nb-icon">
                        {NOTIF_ICONS[n.type] || <NotificationsIcon fontSize="small" />}
                      </span>
                      <div className="nb-content">
                        <div className="nb-title-text">{n.title}</div>
                        {n.message && <div className="nb-message">{n.message}</div>}
                        <div className="nb-date">{formatDate(n.createdAt)}</div>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </Popover>
        </Toolbar>
      </AppBar>

      {/* Sidebar */}
      <Box component="nav" sx={{ width: { md: DRAWER_WIDTH }, flexShrink: { md: 0 } }}>
        {isDesktop ? (
          <Drawer
            variant="permanent"
            open
            sx={{
              '& .MuiDrawer-paper': {
                width: DRAWER_WIDTH,
                borderRight: `1px solid ${theme.palette.divider}`,
                boxShadow: 'none',
                top: 0,
                height: '100vh'
              }
            }}
          >
            {drawerContent}
          </Drawer>
        ) : (
          <Drawer
            variant="temporary"
            open={mobileOpen}
            onClose={() => setMobileOpen(false)}
            ModalProps={{ keepMounted: true }}
            sx={{ '& .MuiDrawer-paper': { width: DRAWER_WIDTH } }}
          >
            {drawerContent}
          </Drawer>
        )}
      </Box>

      {/* Main content */}
      <Box
        component="main"
        sx={{
          flexGrow: 1,
          width: { md: `calc(100% - ${DRAWER_WIDTH}px)` },
          mt: '56px',
          bgcolor: 'background.default',
          minHeight: 'calc(100vh - 56px)'
        }}
      >
        <Box sx={{ p: { xs: 2, sm: 3 }, maxWidth: 1400, mx: 'auto' }}>
          <Outlet />
        </Box>
      </Box>
    </Box>
  );
}
