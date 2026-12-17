import { Outlet } from 'react-router-dom'
import SideNav from './SideNav'
import TopBar from './TopBar'

/** Giriş yapılmış sayfaların iskeleti: üst çubuk + rol bazlı sol menü + sayfa içeriği. */
export default function AppLayout() {
  return (
    <div className="flex min-h-full flex-col">
      <TopBar />
      <div className="flex flex-1">
        <SideNav />
        <main className="min-w-0 flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
