import {
  Bell,
  CircleDashed,
  ClipboardList,
  FileText,
  History,
  LayoutDashboard,
  Package,
  Plane,
  ScrollText,
  Settings,
  ShieldUser,
  UserRound,
  Users,
  Warehouse,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { ROLE_HOME } from '../types/auth'
import type { Role } from '../types/auth'

export interface NavItem {
  /** data-testid="nav-{key}" */
  key: string
  label: string
  to: string
  icon: LucideIcon
}

export interface NavGroup {
  title: string
  items: NavItem[]
}

const dashboard = (role: Role): NavItem => ({ key: 'dashboard', label: 'Pano', to: ROLE_HOME[role], icon: LayoutDashboard })
const USERS: NavItem = { key: 'users', label: 'Kullanıcılar', to: '/admin/users', icon: Users }

const INVENTORY: NavGroup = {
  title: 'Envanter',
  items: [
    { key: 'aircraft-types', label: 'Uçak tipleri', to: '/admin/aircraft-types', icon: Plane },
    { key: 'fleet', label: 'Üs / filo / uçak', to: '/admin/fleet', icon: Warehouse },
    { key: 'munitions', label: 'Harici yükler', to: '/admin/munitions', icon: Package },
    { key: 'zone-types', label: 'Kısıtlı bölge tipleri', to: '/admin/zone-types', icon: CircleDashed },
  ],
}
const RECORDS: NavGroup = {
  title: 'Kayıtlar',
  items: [{ key: 'audit-logs', label: 'Denetim kayıtları', to: '/admin/audit-logs', icon: ScrollText }],
}
const ACCOUNT: NavGroup = {
  title: 'Hesabım',
  items: [
    { key: 'notifications', label: 'Bildirimler', to: '/notifications', icon: Bell },
    { key: 'profile', label: 'Profilim', to: '/profile', icon: UserRound },
  ],
}

/** Rol bazlı menü; en üstte her rolün kendi panosu vardır. */
export const MENU: Record<Role, NavGroup[]> = {
  SUPER_ADMIN: [
    { title: 'Genel', items: [dashboard('SUPER_ADMIN')] },
    {
      title: 'Kullanıcı yönetimi',
      items: [{ key: 'super-admins', label: 'Yönetici hesapları', to: '/super-admin/admins', icon: ShieldUser }, USERS],
    },
    INVENTORY,
    RECORDS,
    { title: 'Sistem', items: [{ key: 'super-settings', label: 'Sistem ayarları', to: '/super-admin/settings', icon: Settings }] },
    ACCOUNT,
  ],
  ADMIN: [
    { title: 'Genel', items: [dashboard('ADMIN')] },
    { title: 'Kullanıcı yönetimi', items: [USERS] },
    INVENTORY,
    RECORDS,
    ACCOUNT,
  ],
  PLANNER: [
    {
      title: 'Genel',
      items: [dashboard('PLANNER'), { key: 'missions', label: 'Görevlerim', to: '/planner/missions', icon: ClipboardList }],
    },
    {
      title: 'Planlama araçları',
      items: [{ key: 'calc-history', label: 'Hesap geçmişi', to: '/planner/calculations', icon: History }],
    },
    ACCOUNT,
  ],
  PILOT: [
    {
      title: 'Genel',
      items: [dashboard('PILOT'), { key: 'pilot-missions', label: 'Görevlerim', to: '/pilot/missions', icon: ClipboardList }],
    },
    { title: 'Arşiv', items: [{ key: 'kneeboards', label: 'Uçuş kartlarım', to: '/pilot/kneeboards', icon: FileText }] },
    ACCOUNT,
  ],
}
