import { useEffect, useRef } from 'react'
import type { ReactNode } from 'react'

interface ModalProps {
  title: string
  testId: string
  onClose: () => void
  children: ReactNode
  width?: string
}

/** Ekranın ortasında açılan pencere. Esc ile kapanır. FormModal ve ConfirmDialog bunu kullanır. */
export default function Modal({ title, testId, onClose, children, width = 'max-w-xl' }: ModalProps) {
  const dialogRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  // Klavye odağı pencereye geçer, kapanınca açan butona döner
  useEffect(() => {
    const opener = document.activeElement
    dialogRef.current?.focus()
    return () => {
      if (opener instanceof HTMLElement) opener.focus({ preventScroll: true })
    }
  }, [])

  return (
    <div className="fixed inset-0 z-40 flex items-center justify-center bg-black/65 p-4">
      <div
        ref={dialogRef}
        tabIndex={-1}
        data-testid={testId}
        role="dialog"
        aria-modal="true"
        aria-label={title}
        className={`flex max-h-full w-full ${width} animate-open flex-col rounded-dialog border border-control bg-panel outline-none`}
      >
        <header className="border-b border-line px-5 py-3">
          <h2 className="font-display text-sub font-semibold">{title}</h2>
        </header>
        {children}
      </div>
    </div>
  )
}
