import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { ROLE_LABELS } from '../types/auth'
import NotificationBell from './NotificationBell'

/** Giriş yapılmış sayfaların ortak üst çubuğu. */
export default function TopBar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  if (!user) {
    return null
  }

  async function handleLogout() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <header className="flex items-center justify-between border-b border-line bg-panel px-6 py-3">
      <span className="font-mono text-lg font-bold tracking-[0.3em] text-accent">CAS-FMS</span>

      <div className="flex items-center gap-6">
        <NotificationBell />
        <div className="text-right">
          <div data-testid="current-user" className="text-sm text-fg">
            {user.rank} {user.fullName}
          </div>
          <div data-testid="current-role" className="font-mono text-xs uppercase tracking-wider text-muted">
            {ROLE_LABELS[user.role]}
          </div>
        </div>
        <button
          type="button"
          data-testid="logout-button"
          onClick={handleLogout}
          className="border border-line px-4 py-1.5 font-mono text-xs uppercase tracking-widest text-fg hover:border-danger hover:text-danger"
        >
          Çıkış
        </button>
      </div>
    </header>
  )
}
