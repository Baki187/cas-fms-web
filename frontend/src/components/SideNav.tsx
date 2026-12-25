import { useState } from 'react'
import { NavLink } from 'react-router-dom'
import { PanelLeftClose, PanelLeftOpen, UserRound } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { usePreferences } from '../context/PreferencesContext'
import type { SystemStatusState } from '../hooks/useSystemStatus'
import { ROLE_LABELS } from '../types/auth'
import SidebarSystemStatus from './SidebarSystemStatus'
import { MENU } from './navigation'

/**
 * Sol menü: üstte rol bazlı bölümler (sığmazsa kendi içinde kayar), altta sabit alan.
 * Aktif öğe: NavLink (alt adreslerde de aktif kalır, ör. /planner/missions/5). Daraltılınca yalnızca ikonlar kalır.
 */
export default function SideNav({ system }: { system: SystemStatusState }) {
  const { user } = useAuth()
  const { preferences } = usePreferences()
  // Ayar yalnızca açılıştaki durumu belirler; buton o oturumda değiştirir
  const [collapsed, setCollapsed] = useState(preferences.sidebarCollapsed)
  if (!user) return null

  const name = `${user.rank} ${user.fullName}`
  const role = ROLE_LABELS[user.role]
  const toggleLabel = collapsed ? 'Menüyü genişlet' : 'Menüyü daralt'
  const ToggleIcon = collapsed ? PanelLeftOpen : PanelLeftClose
  // Satır düzeni menü öğeleriyle aynı: daraltınca ikonların yeri değişmez
  const rowClass = `flex w-full items-center gap-3 ${collapsed ? 'justify-center px-0' : 'pr-3 pl-5'}`

  return (
    <aside
      data-collapsed={collapsed ? 'true' : 'false'}
      className={`sticky top-15 flex h-[calc(100dvh-3.75rem)] shrink-0 flex-col self-start border-r border-line bg-panel ${collapsed ? 'w-16' : 'w-56'}`}
    >
      <nav data-testid="side-nav" aria-label="Ana menü" className="min-h-0 flex-1 overflow-y-auto py-3 [scrollbar-width:thin]">
        {MENU[user.role].map((group) => (
          <div key={group.title} className={collapsed ? 'border-line not-first:mt-2 not-first:border-t not-first:pt-2' : 'mb-3'}>
            <h2 className={collapsed ? 'sr-only' : 'px-5 pb-1 text-small font-medium text-muted'}>{group.title}</h2>
            <ul>
              {group.items.map(({ key, label, to, icon: Icon }) => (
                <li key={key}>
                  <NavLink
                    to={to}
                    data-testid={`nav-${key}`}
                    title={collapsed ? label : undefined}
                    aria-label={collapsed ? label : undefined}
                    className={({ isActive }) =>
                      `flex h-9 items-center gap-3 border-l-3 font-display font-semibold focus-visible:-outline-offset-2 ${
                        collapsed ? 'justify-center pr-0.75' : 'pr-3 pl-4.5'
                      } ${isActive ? 'border-action bg-action/10 text-action' : 'border-transparent text-fg hover:bg-inset'}`
                    }
                  >
                    <Icon aria-hidden size={18} className="shrink-0" />
                    {!collapsed && label}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>

      <div className="shrink-0 border-t border-line">
        <div
          data-testid="sidebar-user-card"
          title={collapsed ? `${name}, ${role}` : undefined}
          className={`${rowClass} py-2.5`}
        >
          <UserRound aria-hidden={!collapsed} aria-label={collapsed ? `${name}, ${role}` : undefined} size={18} className="shrink-0 text-muted" />
          {!collapsed && (
            <div className="min-w-0">
              <div className="font-medium break-words">{name}</div>
              <div className="num text-small text-muted">
                {user.serviceNumber}, {role}
              </div>
            </div>
          )}
        </div>
        <SidebarSystemStatus system={system} collapsed={collapsed} rowClass={rowClass} />
        <button
          type="button"
          data-testid="sidebar-collapse"
          aria-expanded={!collapsed}
          aria-label={toggleLabel}
          title={collapsed ? toggleLabel : undefined}
          onClick={() => setCollapsed(!collapsed)}
          className={`${rowClass} h-10 border-t border-line font-display font-semibold text-muted hover:bg-inset hover:text-fg focus-visible:-outline-offset-2`}
        >
          <ToggleIcon aria-hidden size={18} className="shrink-0" />
          {!collapsed && toggleLabel}
        </button>
      </div>
    </aside>
  )
}
