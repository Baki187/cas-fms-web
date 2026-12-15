import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import type { Role } from '../types/auth'
import LoadingScreen from './LoadingScreen'

interface ProtectedRouteProps {
  /** Erişebilecek roller; verilmezse giriş yapmış herkes erişir. */
  roles?: Role[]
}

/** Oturum yoksa → /login, rol uymuyorsa → /unauthorized. */
export default function ProtectedRoute({ roles }: ProtectedRouteProps) {
  const { user, loading } = useAuth()

  if (loading) {
    return <LoadingScreen />
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />
  }
  return <Outlet />
}
