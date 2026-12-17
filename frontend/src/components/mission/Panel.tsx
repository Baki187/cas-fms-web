import type { ReactNode } from 'react'

/** Başlıklı panel kutusu. */
export default function Panel({ title, children, className = '', testId }: { title: string; children: ReactNode; className?: string; testId?: string }) {
  return (
    <section data-testid={testId} className={`border border-line bg-panel p-4 ${className}`}>
      <h2 className="mb-3 font-mono text-xs font-bold uppercase tracking-widest text-muted">{title}</h2>
      {children}
    </section>
  )
}
