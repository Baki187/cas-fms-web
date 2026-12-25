import { Outlet } from 'react-router-dom'
import { BreadcrumbProvider } from '../context/BreadcrumbContext'
import { useAuth } from '../context/AuthContext'
import { PreferencesProvider } from '../context/PreferencesContext'
import { useSystemStatus } from '../hooks/useSystemStatus'
import SideNav from './SideNav'
import SystemAnnouncement from './SystemAnnouncement'
import TopBar from './TopBar'

/** Giriş yapılmış sayfaların iskeleti. Üst çubuk ve menü sabit kalır, sayfa içeriği kayar. */
export default function AppLayout() {
  const { user } = useAuth()
  const system = useSystemStatus()
  if (!user) return null
  return (
    <PreferencesProvider key={user.id} userId={user.id}>
      <BreadcrumbProvider>
        <div className="flex min-h-full flex-col">
          <TopBar system={system} />
          <div className="flex flex-1">
            <SideNav system={system} />
            <div className="flex min-w-0 flex-1 flex-col">
              <SystemAnnouncement />
              <main className="w-full max-w-[1760px] flex-1 p-6">
                <Outlet />
              </main>
            </div>
          </div>
        </div>
      </BreadcrumbProvider>
    </PreferencesProvider>
  )
}
