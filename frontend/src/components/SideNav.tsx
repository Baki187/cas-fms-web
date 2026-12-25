import { NavLink } from 'react-router-dom'
import {
  CircleDashed,
  ClipboardList,
  LayoutDashboard,
  Package,
  Plane,
  ScrollText,
  Settings,
  ShieldUser,
  Users,
  Warehouse,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { ROLE_HOME } from '../types/auth'
import type { Role } from '../types/auth'

interface NavItem {
  /** data-testid="nav-{key}" */
  key: string
  label: string
  to: string
  icon: LucideIcon
}

interface NavGroup {
  /** Bölüm başlığı; iki öğelik menülerde yazılmaz. */
  title?: string
  items: NavItem[]
}

const dashboard = (role: Role): NavItem => ({ key: 'dashboard', label: 'Pano', to: ROLE_HOME[role], icon: LayoutDashboard })
const USERS: NavItem = { key: 'users', label: 'Kullanıcılar', to: '/admin/users', icon: Users }

/** Sıra veri bağımlılığını izler: istasyon uyumluluğu için önce harici yük, uçak için önce tip gerekir. */
const INVENTORY: NavGroup = {
  title: 'Envanter',
  items: [
    { key: 'munitions', label: 'Harici yükler', to: '/admin/munitions', icon: Package },
    { key: 'aircraft-types', label: 'Uçak tipleri', to: '/admin/aircraft-types', icon: Plane },
    { key: 'fleet', label: 'Üs / filo / uçak', to: '/admin/fleet', icon: Warehouse },
    { key: 'zone-types', label: 'Kısıtlı bölge tipleri', to: '/admin/zone-types', icon: CircleDashed },
  ],
}
const RECORDS: NavGroup = {
  title: 'Kayıtlar',
  items: [{ key: 'audit-logs', label: 'Denetim kayıtları', to: '/admin/audit-logs', icon: ScrollText }],
}

/** Rol bazlı menü; en üstte her rolün kendi panosu vardır. Aktif öğe: NavLink (alt adreslerde de aktif kalır, ör. /planner/missions/5). */
const MENU: Record<Role, NavGroup[]> = {
  SUPER_ADMIN: [
    { title: 'Genel', items: [dashboard('SUPER_ADMIN')] },
    {
      title: 'Kullanıcı yönetimi',
      items: [USERS, { key: 'super-admins', label: 'Yönetici hesapları', to: '/super-admin/admins', icon: ShieldUser }],
    },
    INVENTORY,
    RECORDS,
    { title: 'Sistem', items: [{ key: 'super-settings', label: 'Sistem ayarları', to: '/super-admin/settings', icon: Settings }] },
  ],
  ADMIN: [
    { title: 'Genel', items: [dashboard('ADMIN')] },
    { title: 'Kullanıcı yönetimi', items: [USERS] },
    INVENTORY,
    RECORDS,
  ],
  PLANNER: [{ items: [dashboard('PLANNER'), { key: 'missions', label: 'Görevlerim', to: '/planner/missions', icon: ClipboardList }] }],
  PILOT: [{ items: [dashboard('PILOT'), { key: 'pilot-missions', label: 'Görevlerim', to: '/pilot/missions', icon: ClipboardList }] }],
}

export default function SideNav() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <nav data-testid="side-nav" aria-label="Ana menü" className="w-56 shrink-0 border-r border-line bg-panel py-4">
      {MENU[user.role].map((group, i) => (
        <div key={group.title ?? i} className="mb-4">
          {group.title && <h2 className="px-5 pb-1 text-small font-medium text-muted">{group.title}</h2>}
          <ul>
            {group.items.map(({ key, label, to, icon: Icon }) => (
              <li key={key}>
                <NavLink
                  to={to}
                  data-testid={`nav-${key}`}
                  className={({ isActive }) =>
                    `flex h-10 items-center gap-3 border-l-3 pr-3 pl-4.5 font-display font-semibold focus-visible:-outline-offset-2 ${
                      isActive ? 'border-action bg-action/10 text-action' : 'border-transparent text-fg hover:bg-inset'
                    }`
                  }
                >
                  <Icon aria-hidden size={18} />
                  {label}
                </NavLink>
              </li>
            ))}
          </ul>
        </div>
      ))}
    </nav>
  )
}
