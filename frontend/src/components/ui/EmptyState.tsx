import type { ReactNode } from 'react'

/** Boş durum: ne yapılacağını söyleyen tek cümle ve varsa eylem. */
export default function EmptyState({ children, action, testId }: { children: ReactNode; action?: ReactNode; testId?: string }) {
  return (
    <div data-testid={testId} className="flex flex-col items-center gap-3 px-4 py-8 text-center text-muted">
      <p>{children}</p>
      {action}
    </div>
  )
}
