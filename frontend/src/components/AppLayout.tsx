import { Outlet } from 'react-router-dom'
import SideNav from './SideNav'
import SystemAnnouncement from './SystemAnnouncement'
import TopBar from './TopBar'

/** Giriş yapılmış sayfaların iskeleti: üst çubuk + duyuru bandı + rol bazlı sol menü + sayfa içeriği. */
export default function AppLayout() {
  return (
    <div className="flex min-h-full flex-col">
      <TopBar />
      <SystemAnnouncement />
      <div className="flex flex-1">
        <SideNav />
        <main className="min-w-0 max-w-[1760px] flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
