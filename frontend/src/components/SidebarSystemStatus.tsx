import { Circle, CircleCheck, OctagonX, TriangleAlert } from 'lucide-react'
import type { SystemStatusState } from '../hooks/useSystemStatus'

type Tone = 'ok' | 'warn' | 'danger' | 'unknown'

const TONES = {
  ok: { icon: CircleCheck, color: 'text-ok' },
  warn: { icon: TriangleAlert, color: 'text-warn' },
  danger: { icon: OctagonX, color: 'text-danger' },
  unknown: { icon: Circle, color: 'text-muted' },
}

/** Sunucuya ulaşılamazsa hava durumu servisi ve bakım modu bilinmez: eski değer gösterilmez. */
function indicators({ connection, status }: SystemStatusState): { key: string; tone: Tone; text: string }[] {
  if (connection === 'checking') return [{ key: 'server', tone: 'unknown', text: 'Sunucu kontrol ediliyor' }]
  if (!status) return [{ key: 'server', tone: 'danger', text: 'Sunucu çevrimdışı' }]
  return [
    { key: 'server', tone: 'ok', text: 'Sunucu çevrimiçi' },
    status.weatherService === 'UP'
      ? { key: 'weather', tone: 'ok', text: 'Hava servisi çalışıyor' }
      : { key: 'weather', tone: 'warn', text: 'Hava servisi kapalı' },
    status.maintenanceMode
      ? { key: 'maintenance', tone: 'warn', text: 'Bakım modu açık' }
      : { key: 'maintenance', tone: 'ok', text: 'Bakım modu kapalı' },
  ]
}

interface SidebarSystemStatusProps {
  system: SystemStatusState
  collapsed: boolean
  rowClass: string
}

/** Menü altındaki sistem durumu göstergeleri; daraltılmış menüde metin ipucuna taşınır. */
export default function SidebarSystemStatus({ system, collapsed, rowClass }: SidebarSystemStatusProps) {
  return (
    <ul data-testid="sidebar-system-status" aria-label="Sistem durumu" className="pb-2">
      {indicators(system).map(({ key, tone, text }) => {
        const { icon: Icon, color } = TONES[tone]
        return (
          <li
            key={key}
            data-testid={`sidebar-status-${key}`}
            data-tone={tone}
            title={collapsed ? text : undefined}
            className={`${rowClass} py-0.75 text-small font-medium`}
          >
            <Icon aria-hidden size={15} className={`mx-0.5 shrink-0 ${color}`} />
            <span className={collapsed ? 'sr-only' : 'text-muted'}>{text}</span>
          </li>
        )
      })}
    </ul>
  )
}
