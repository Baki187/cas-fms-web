import { NavLink } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { ROLE_HOME } from '../types/auth'
import type { Role } from '../types/auth'

interface NavItem {
  /** data-testid="nav-{key}" */
  key: string
  label: string
  to: string
}

const ADMIN_MENU: NavItem[] = [
  { key: 'users', label: 'Kullanıcılar', to: '/admin/users' },
  { key: 'audit-logs', label: 'Denetim Kayıtları', to: '/admin/audit-logs' },
  { key: 'munitions', label: 'Harici Yükler', to: '/admin/munitions' },
  { key: 'aircraft-types', label: 'Uçak Tipleri', to: '/admin/aircraft-types' },
  { key: 'fleet', label: 'Üs / Filo / Uçak', to: '/admin/fleet' },
  { key: 'zone-types', label: 'Kısıtlı Bölge Tipleri', to: '/admin/zone-types' },
]

/** Rol bazlı menü; en üstte her rolün kendi panosu vardır. Aktif öğe: NavLink (alt adreslerde de aktif kalır, ör. /planner/missions/5). */
const MENU: Record<Role, NavItem[]> = {
  SUPER_ADMIN: [
    ...ADMIN_MENU,
    { key: 'super-admins', label: 'Yönetici Hesapları', to: '/super-admin/admins' },
    { key: 'super-settings', label: 'Sistem Ayarları', to: '/super-admin/settings' },
  ],
  ADMIN: ADMIN_MENU,
  PLANNER: [{ key: 'missions', label: 'Görevlerim', to: '/planner/missions' }],
  PILOT: [{ key: 'pilot-missions', label: 'Görevlerim', to: '/pilot/missions' }],
}

export default function SideNav() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <nav data-testid="side-nav" className="w-56 shrink-0 border-r border-line bg-panel py-4">
      <ul>
        {[{ key: 'dashboard', label: 'Pano', to: ROLE_HOME[user.role] }, ...MENU[user.role]].map((item) => (
          <li key={item.key}>
            <NavLink
              to={item.to}
              data-testid={`nav-${item.key}`}
              className={({ isActive }) =>
                `block border-l-2 px-5 py-2 text-sm ${
                  isActive
                    ? 'border-accent bg-accent/10 font-bold text-accent'
                    : 'border-transparent text-fg hover:bg-bg hover:text-accent'
                }`
              }
            >
              {item.label}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  )
}
