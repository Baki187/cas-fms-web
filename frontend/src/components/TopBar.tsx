import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { LogOut } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import type { SystemStatusState } from '../hooks/useSystemStatus'
import Breadcrumb from './Breadcrumb'
import NotificationBell from './NotificationBell'
import TopbarWeather from './TopbarWeather'
import { hasUnsavedChanges, LeaveDialog } from './UnsavedChangesGuard'
import UserMenu from './UserMenu'
import Button from './ui/Button'

/** Giriş yapılmış sayfaların ortak üst çubuğu: solda sayfa konumu, sağda hava durumu, bildirimler ve kullanıcı. */
export default function TopBar({ system }: { system: SystemStatusState }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [confirmLogout, setConfirmLogout] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  if (!user) {
    return null
  }

  async function handleLogout() {
    setLoggingOut(true)
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <>
      <header className="sticky top-0 z-30 flex h-15 shrink-0 items-center justify-between gap-6 border-b border-line bg-panel px-5">
        <div className="flex min-w-0 items-center gap-5">
          <span className="font-display text-value font-semibold whitespace-nowrap">CAS-FMS</span>
          <Breadcrumb role={user.role} />
        </div>

        <div className="flex shrink-0 items-center gap-3">
          <TopbarWeather system={system} />
          <NotificationBell />
          <UserMenu user={user} />
          <Button icon={LogOut} data-testid="logout-button" onClick={() => (hasUnsavedChanges() ? setConfirmLogout(true) : void handleLogout())}>
            Çıkış
          </Button>
        </div>
      </header>
      {confirmLogout && (
        <LeaveDialog busy={loggingOut} onConfirm={handleLogout} onCancel={() => setConfirmLogout(false)} />
      )}
    </>
  )
}
