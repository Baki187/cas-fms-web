import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter, createRoutesFromElements, Navigate, Route, RouterProvider } from 'react-router-dom'
import '@fontsource/barlow/400.css'
import '@fontsource/barlow/500.css'
import '@fontsource/barlow/600.css'
import '@fontsource/barlow-semi-condensed/500.css'
import '@fontsource/barlow-semi-condensed/600.css'
import './index.css'
import AppLayout from './components/AppLayout'
import LoadingScreen from './components/LoadingScreen'
import ProtectedRoute from './components/ProtectedRoute'
import { AuthProvider, useAuth } from './context/AuthContext'
import { ToastProvider } from './context/ToastContext'
import LoginPage from './pages/LoginPage'
import NotificationsPage from './pages/NotificationsPage'
import ProfilePage from './pages/ProfilePage'
import UnauthorizedPage from './pages/UnauthorizedPage'
import AdminDashboardPage from './pages/admin/AdminDashboardPage'
import AircraftTypesPage from './pages/admin/AircraftTypesPage'
import AuditLogsPage from './pages/admin/AuditLogsPage'
import FleetPage from './pages/admin/FleetPage'
import MunitionsPage from './pages/admin/MunitionsPage'
import UsersPage from './pages/admin/UsersPage'
import ZoneTypesPage from './pages/admin/ZoneTypesPage'
import KneeboardsPage from './pages/pilot/KneeboardsPage'
import PilotDashboardPage from './pages/pilot/PilotDashboardPage'
import PilotMissionDetailPage from './pages/pilot/PilotMissionDetailPage'
import PilotMissionListPage from './pages/pilot/PilotMissionListPage'
import CalculationHistoryPage from './pages/planner/CalculationHistoryPage'
import MissionListPage from './pages/planner/MissionListPage'
import MissionWorkspacePage from './pages/planner/MissionWorkspacePage'
import PlannerDashboardPage from './pages/planner/PlannerDashboardPage'
import AdminAccountsPage from './pages/super-admin/AdminAccountsPage'
import SuperAdminDashboardPage from './pages/super-admin/SuperAdminDashboardPage'
import SystemSettingsPage from './pages/super-admin/SystemSettingsPage'
import { ROLE_HOME } from './types/auth'

/** Kök adresler → giriş yapılmışsa kullanıcının kendi panosu, değilse /login. */
function RootRedirect() {
  const { user, loading } = useAuth()
  if (loading) {
    return <LoadingScreen />
  }
  return <Navigate to={user ? ROLE_HOME[user.role] : '/login'} replace />
}

/** Data router: kaydedilmemiş değişiklik uyarısı (useBlocker) yalnızca bununla çalışır. */
const router = createBrowserRouter(
  createRoutesFromElements(
    <>
      <Route path="/" element={<RootRedirect />} />
      <Route path="/login" element={<LoginPage />} />

      {/* Giriş yapılmış sayfalar: ortak üst çubuk + rol bazlı sol menü */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/unauthorized" element={<UnauthorizedPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/notifications" element={<NotificationsPage />} />

          <Route element={<ProtectedRoute roles={['SUPER_ADMIN']} />}>
            <Route path="/super-admin" element={<RootRedirect />} />
            <Route path="/super-admin/dashboard" element={<SuperAdminDashboardPage />} />
            <Route path="/super-admin/admins" element={<AdminAccountsPage />} />
            <Route path="/super-admin/settings" element={<SystemSettingsPage />} />
          </Route>
          {/* Pano role özeldir: SUPER_ADMIN'in kendi panosu vardır (REQ-DASH-02) */}
          <Route element={<ProtectedRoute roles={['ADMIN']} />}>
            <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
          </Route>
          <Route element={<ProtectedRoute roles={['ADMIN', 'SUPER_ADMIN']} />}>
            <Route path="/admin" element={<RootRedirect />} />
            <Route path="/admin/users" element={<UsersPage />} />
            <Route path="/admin/audit-logs" element={<AuditLogsPage />} />
            <Route path="/admin/munitions" element={<MunitionsPage />} />
            <Route path="/admin/aircraft-types" element={<AircraftTypesPage />} />
            <Route path="/admin/fleet" element={<FleetPage />} />
            <Route path="/admin/zone-types" element={<ZoneTypesPage />} />
          </Route>
          <Route element={<ProtectedRoute roles={['PLANNER']} />}>
            <Route path="/planner" element={<RootRedirect />} />
            <Route path="/planner/dashboard" element={<PlannerDashboardPage />} />
            <Route path="/planner/missions" element={<MissionListPage />} />
            <Route path="/planner/missions/:id" element={<MissionWorkspacePage />} />
            <Route path="/planner/calculations" element={<CalculationHistoryPage />} />
          </Route>
          <Route element={<ProtectedRoute roles={['PILOT']} />}>
            <Route path="/pilot" element={<RootRedirect />} />
            <Route path="/pilot/dashboard" element={<PilotDashboardPage />} />
            <Route path="/pilot/missions" element={<PilotMissionListPage />} />
            <Route path="/pilot/missions/:id" element={<PilotMissionDetailPage />} />
            <Route path="/pilot/kneeboards" element={<KneeboardsPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<RootRedirect />} />
    </>,
  ),
)

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AuthProvider>
      <ToastProvider>
        <RouterProvider router={router} />
      </ToastProvider>
    </AuthProvider>
  </StrictMode>,
)
