import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import './index.css'
import AppLayout from './components/AppLayout'
import LoadingScreen from './components/LoadingScreen'
import PlaceholderPage from './components/PlaceholderPage'
import ProtectedRoute from './components/ProtectedRoute'
import { AuthProvider, useAuth } from './context/AuthContext'
import LoginPage from './pages/LoginPage'
import UnauthorizedPage from './pages/UnauthorizedPage'
import { ROLE_HOME } from './types/auth'

/** "/" → giriş yapılmışsa kendi ana sayfası, değilse /login. */
function RootRedirect() {
  const { user, loading } = useAuth()
  if (loading) {
    return <LoadingScreen />
  }
  return <Navigate to={user ? ROLE_HOME[user.role] : '/login'} replace />
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<RootRedirect />} />
          <Route path="/login" element={<LoginPage />} />

          {/* Giriş yapılmış sayfalar: ortak üst çubuk */}
          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path="/unauthorized" element={<UnauthorizedPage />} />

              <Route element={<ProtectedRoute roles={['ADMIN']} />}>
                <Route path="/admin" element={<PlaceholderPage title="Yönetim Paneli" />} />
              </Route>
              <Route element={<ProtectedRoute roles={['PLANNER']} />}>
                <Route path="/planner" element={<PlaceholderPage title="Görev Planlama" />} />
              </Route>
              <Route element={<ProtectedRoute roles={['PILOT']} />}>
                <Route path="/pilot" element={<PlaceholderPage title="Görevlerim" />} />
              </Route>
            </Route>
          </Route>

          <Route path="*" element={<RootRedirect />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
)
