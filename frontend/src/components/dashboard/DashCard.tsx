import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import type { BadgeTone } from '../StatusBadge'

const VALUE_CLASSES: Record<BadgeTone, string> = {
  ok: 'text-accent',
  warn: 'text-warn',
  danger: 'text-danger',
  muted: 'text-fg',
}

const BAR_CLASSES: Record<BadgeTone, string> = {
  ok: 'bg-accent',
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
  tone?: BadgeTone
  /** 0–1: değerin toplam içindeki payı, altta çubuk olarak çizilir. */
  share?: number
  /** Değerin altındaki ek bilgi. */
  children?: ReactNode
}

/** Pano kartı: başlık, büyük değer ve ilgili sayfaya bağlantı. */
export default function DashCard({ name, label, value, to, tone = 'ok', share, children }: DashCardProps) {
  return (
    <Link
      to={to}
      data-testid={`dash-card-${name}`}
      className="flex flex-col border border-line bg-panel p-4 hover:border-accent"
    >
      <span className="text-xs uppercase tracking-wider text-muted">{label}</span>
      <span data-testid={`dash-card-${name}-value`} className={`mt-2 font-mono text-3xl font-bold break-words ${VALUE_CLASSES[tone]}`}>
        {value}
      </span>
      {children && <span className="mt-1 text-xs text-muted">{children}</span>}
      {share !== undefined && (
        <span aria-hidden="true" className="mt-3 block h-1.5 bg-line">
          <span className={`block h-full ${BAR_CLASSES[tone]}`} style={{ width: `${share * 100}%` }} />
        </span>
      )}
    </Link>
  )
}

/** Kartların ızgarası. */
export function DashGrid({ children }: { children: ReactNode }) {
  return <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{children}</div>
}
