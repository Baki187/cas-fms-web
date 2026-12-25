import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import type { BadgeTone } from '../StatusBadge'

const VALUE_CLASSES: Record<BadgeTone, string> = {
  ok: 'text-ok',
  warn: 'text-warn',
  danger: 'text-danger',
  muted: 'text-fg',
}

const BAR_CLASSES: Record<BadgeTone, string> = {
  ok: 'bg-ok',
  warn: 'bg-warn',
  danger: 'bg-danger',
  muted: 'bg-muted',
}

interface DashCardProps {
  /** data-testid: kart "dash-card-{name}", değer "dash-card-{name}-value". */
  name: string
  label: string
  value: ReactNode
  /** Kartın açtığı sayfa. */
  to: string
  /** Yalnızca durum bildiren değerler renklidir; sayılar nötr kalır. */
  tone?: BadgeTone
  /** 0–1: değerin toplam içindeki payı, altta çubuk olarak çizilir. */
  share?: number
  /** Değerin altındaki ek bilgi. */
  children?: ReactNode
}

/** Pano göstergesi: başlık, büyük değer ve ilgili sayfaya bağlantı. DashGrid içinde kullanılır. */
export default function DashCard({ name, label, value, to, tone = 'muted', share, children }: DashCardProps) {
  return (
    <Link
      to={to}
      data-testid={`dash-card-${name}`}
      className="flex min-w-0 flex-col bg-panel px-4 py-3 transition-colors duration-150 hover:bg-inset focus-visible:-outline-offset-2"
    >
      <span className="font-medium text-muted">{label}</span>
      <span data-testid={`dash-card-${name}-value`} className={`num text-gauge font-semibold break-words ${VALUE_CLASSES[tone]}`}>
        {value}
      </span>
      {children && <span className="text-small text-muted">{children}</span>}
      {share !== undefined && (
        <span aria-hidden="true" className="mt-2 block h-1.5 rounded-panel bg-inset">
          <span className={`block h-full rounded-panel ${BAR_CLASSES[tone]}`} style={{ width: `${share * 100}%` }} />
        </span>
      )}
    </Link>
  )
}

/** Göstergelerin ızgarası: tek çerçeve, aralarında ince çizgi. Sütunlar `className` ile verilir. */
export function DashGrid({ children, className }: { children: ReactNode; className: string }) {
  return <div className={`grid gap-px overflow-hidden rounded-panel border border-line bg-line ${className}`}>{children}</div>
}
