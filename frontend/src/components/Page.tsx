import type { ReactNode } from 'react'
import ErrorBanner from './ErrorBanner'

interface PageProps {
  title: string
  /** Sayfa düzeyindeki hata (listeleme, silme, satır eylemleri) → başlığın altında error-banner. */
  error?: string | null
  onDismissError?: () => void
  children: ReactNode
}

/** Admin sayfalarının ortak iskeleti: başlık (page-title) + genel hata + içerik. */
export default function Page({ title, error = null, onDismissError, children }: PageProps) {
  return (
    <section>
      <h1 data-testid="page-title" className="mb-5 font-mono text-xl font-bold uppercase tracking-widest text-accent">
        {title}
      </h1>
      <ErrorBanner message={error} onClose={onDismissError} />
      {children}
    </section>
  )
}
