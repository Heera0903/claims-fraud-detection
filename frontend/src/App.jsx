import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './auth/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import AppLayout from './components/AppLayout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import FraudAnalysisPage from './pages/FraudAnalysisPage';
import AnalysisHistoryPage from './pages/AnalysisHistoryPage';
import AnalysisDetailPage from './pages/AnalysisDetailPage';
import ProvidersPage from './pages/ProvidersPage';
import ProviderDetailsPage from './pages/ProviderDetailsPage';
import GeographicPage from './pages/GeographicPage';
import ReportsPage from './pages/ReportsPage';
import AssignedCasesPage from './pages/AssignedCasesPage';
import CaseDetailPage from './pages/CaseDetailPage';
import TeamPage from './pages/TeamPage';
import UserManagementPage from './pages/UserManagementPage';

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="analysis" element={<FraudAnalysisPage />} />
        <Route path="analysis/history" element={<AnalysisHistoryPage />} />
        <Route path="analysis/:analysisId" element={<AnalysisDetailPage />} />
        <Route path="providers" element={<ProvidersPage />} />
        <Route path="providers/:providerId" element={<ProviderDetailsPage />} />
        <Route path="geographic" element={<GeographicPage />} />
        <Route path="reports" element={<ReportsPage />} />
        <Route path="cases" element={<AssignedCasesPage />} />
        <Route path="cases/:caseId" element={<CaseDetailPage />} />
        <Route
          path="team"
          element={
            <ProtectedRoute roles={['MANAGER', 'ADMIN']}>
              <TeamPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="users"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <UserManagementPage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
      </Routes>
    </AuthProvider>
  );
}
