import { Outlet } from 'react-router-dom'
import TopBar from './TopBar'

/** Giriş yapılmış sayfaların iskeleti: üst çubuk + sayfa içeriği. */
export default function AppLayout() {
  return (
    <div className="flex min-h-full flex-col">
      <TopBar />
      <main className="flex-1 p-6">
        <Outlet />
      </main>
    </div>
  )
}
