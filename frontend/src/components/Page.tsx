import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import { createPortal } from 'react-dom'
import ErrorBanner from './ErrorBanner'

/** Başlık bandının sağındaki eylem alanı (DOM öğesi). */
const ActionsSlot = createContext<HTMLElement | null>(null)

interface PageProps {
  title: string
  /** Menüdeki bölüm adı (ör. "Envanter"); başlığın üstünde görünür. */
  section?: string
  /** Sayfa düzeyindeki hata (listeleme, silme, satır eylemleri) → başlığın altında error-banner. */
  error?: string | null
  onDismissError?: () => void
  children: ReactNode
}

/** Sayfaların ortak iskeleti: başlık bandı (page-title + ana eylemler) + genel hata + içerik. */
export default function Page({ title, section, error = null, onDismissError, children }: PageProps) {
  const [slot, setSlot] = useState<HTMLElement | null>(null)
  return (
    <section>
      <header className="mb-4 flex min-h-13 flex-wrap items-end justify-between gap-x-6 gap-y-3">
        <div>
          {section && <p className="text-small font-medium text-muted">{section}</p>}
          <PageTitle>{title}</PageTitle>
        </div>
        <div ref={setSlot} className="flex flex-wrap items-center gap-2" />
      </header>
      <ErrorBanner message={error} onClose={onDismissError} />
      <ActionsSlot value={slot}>{children}</ActionsSlot>
    </section>
  )
}

export function PageTitle({ children }: { children: ReactNode }) {
  return (
    <h1 data-testid="page-title" className="font-display text-title font-semibold break-words">
      {children}
    </h1>
  )
}

/** Sayfanın ana eylemini, içerikteki bir bileşenden başlık bandına taşır. */
export function PageActions({ children }: { children: ReactNode }) {
  const slot = useContext(ActionsSlot)
  return slot && createPortal(children, slot)
}
