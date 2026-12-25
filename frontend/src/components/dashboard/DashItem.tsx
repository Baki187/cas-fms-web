import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { ChevronRight } from 'lucide-react'

interface DashItemProps {
  to: string
  testId: string
  title: string
  children?: ReactNode
  /** Sağdaki rozet. */
  badge?: ReactNode
  feasible?: boolean
  /** Pilot ekranı: daha yüksek satır, daha büyük yazı. */
  large?: boolean
}

/** Pano listesinin satırı: ilgili görevi açar. */
export default function DashItem({ to, testId, title, children, badge, feasible, large = false }: DashItemProps) {
  return (
    <li className="border-t border-line">
      <Link
        to={to}
        data-testid={testId}
        data-feasible={feasible}
        className={`flex items-center gap-4 px-4 hover:bg-inset focus-visible:-outline-offset-2 ${large ? 'min-h-18 py-3' : 'min-h-13 py-2'}`}
      >
        <span className="min-w-0 flex-1">
          <span className={`block break-words ${large ? 'font-display text-value font-semibold' : 'font-medium'}`}>{title}</span>
          {children}
        </span>
        {badge && <span className="shrink-0">{badge}</span>}
        <ChevronRight aria-hidden size={18} className="shrink-0 text-action" />
      </Link>
    </li>
  )
}
