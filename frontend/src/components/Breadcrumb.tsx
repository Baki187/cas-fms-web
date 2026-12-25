import { Link, useLocation } from 'react-router-dom'
import { useBreadcrumbDetails } from '../context/BreadcrumbContext'
import type { Role } from '../types/auth'
import { MENU } from './navigation'

/** Sayfa konumu: menü öğesi ve varsa sayfanın ayrıntısı ("Görevlerim / Suriye / Yükleme"). */
export default function Breadcrumb({ role }: { role: Role }) {
  const { pathname } = useLocation()
  const details = useBreadcrumbDetails()
  const page = MENU[role].flatMap((group) => group.items).find((item) => pathname === item.to || pathname.startsWith(`${item.to}/`))
  const label = page?.label ?? 'Yetkisiz erişim' // menüde olmayan tek ortak sayfa

  // Ayraçlar metindir (flex değil): Selenium getText() tek satır döndürür
  return (
    <nav data-testid="topbar-breadcrumb" aria-label="Sayfa konumu" className="min-w-0 truncate text-muted">
      {page && details.length > 0 ? (
        <Link to={page.to} className="font-medium text-action hover:underline">
          {label}
        </Link>
      ) : (
        <span aria-current="page" className="font-medium text-fg">
          {label}
        </span>
      )}
      {details.map((detail, i) => {
        const last = i === details.length - 1
        return (
          <span key={i}>
            {' / '}
            <span aria-current={last ? 'page' : undefined} className={last ? 'font-medium text-fg' : undefined}>
              {detail}
            </span>
          </span>
        )
      })}
    </nav>
  )
}
