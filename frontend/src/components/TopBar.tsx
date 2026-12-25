import { Link, useNavigate } from 'react-router-dom'
import { LogOut } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { ROLE_LABELS } from '../types/auth'
import NotificationBell from './NotificationBell'
import Button from './ui/Button'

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
    <header className="flex h-15 shrink-0 items-center justify-between border-b border-line bg-panel px-5">
      <span className="font-display text-value font-semibold">CAS-FMS</span>

      <div className="flex items-center gap-4">
        <NotificationBell />
        <div className="border-l border-line pl-4 text-right">
          <Link to="/profile" data-testid="nav-profile" title="Profilim" className="font-medium hover:text-action hover:underline">
            <span data-testid="current-user">
              {user.rank} {user.fullName}
            </span>
          </Link>
          <div data-testid="current-role" className="text-small text-muted">
            {ROLE_LABELS[user.role]}
          </div>
        </div>
        <Button icon={LogOut} data-testid="logout-button" onClick={handleLogout}>
          Çıkış
        </Button>
      </div>
    </header>
  )
}
