import { useEffect } from 'react'
import type { ReactNode } from 'react'

interface ModalProps {
  title: string
  testId: string
  onClose: () => void
  children: ReactNode
  width?: string
}

/** Ekranın ortasında açılan pencere. Esc ile kapanır. FormModal ve ConfirmDialog bunu kullanır. */
export default function Modal({ title, testId, onClose, children, width = 'max-w-lg' }: ModalProps) {
  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="fixed inset-0 z-40 flex items-center justify-center bg-black/70 p-4">
      <div
        data-testid={testId}
        role="dialog"
        aria-modal="true"
        aria-label={title}
        className={`flex max-h-full w-full ${width} flex-col border border-line bg-panel`}
      >
        <header className="border-b border-line px-5 py-3">
          <h2 className="font-mono text-sm font-bold uppercase tracking-widest text-accent">{title}</h2>
        </header>
        {children}
      </div>
    </div>
  )
}
