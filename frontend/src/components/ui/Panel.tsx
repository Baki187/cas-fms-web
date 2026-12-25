import type { ReactNode } from 'react'

interface PanelProps {
  title: string
  children: ReactNode
  /** Başlığın sağındaki eylem. */
  actions?: ReactNode
  className?: string
  testId?: string
  /** İçerik kenara yaslanır (panel içindeki tablo). */
  flush?: boolean
}

/** Başlıklı panel: başlık solda, varsa eylem sağda. */
export default function Panel({ title, children, actions, className = '', testId, flush = false }: PanelProps) {
  return (
    <section data-testid={testId} className={`rounded-panel border border-line bg-panel ${className}`}>
      <div className="flex min-h-12 flex-wrap items-center justify-between gap-x-4 gap-y-2 px-4 py-1.5">
        <h2 className="font-display text-sub font-semibold">{title}</h2>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
      <div className={flush ? 'border-t border-line' : 'px-4 pb-4'}>{children}</div>
    </section>
  )
}
