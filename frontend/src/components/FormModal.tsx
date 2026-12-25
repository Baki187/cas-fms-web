import type { FormEvent, ReactNode } from 'react'
import ErrorBanner from './ErrorBanner'
import Modal from './Modal'
import Button from './ui/Button'

interface FormModalProps {
  title: string
  /** data-testid öneki: form "{resource}-form", butonlar "{resource}-save-button" / "{resource}-cancel-button". */
  resource: string
  /** Genel hata mesajı; formun üstünde error-banner olarak görünür. */
  error: string | null
  submitting: boolean
  onSubmit: () => void
  onClose: () => void
  children: ReactNode
  submitLabel?: string
}

/** Ortada açılan form penceresi. Tüm ekle/düzenle formları bunu kullanır. */
export default function FormModal({
  title,
  resource,
  error,
  submitting,
  onSubmit,
  onClose,
  children,
  submitLabel = 'Kaydet',
}: FormModalProps) {
  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit()
  }

  return (
    <Modal title={title} testId={`${resource}-form`} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate className="flex min-h-0 flex-col">
        <div className="overflow-y-auto px-5 py-4">
          <ErrorBanner message={error} />
          {children}
        </div>
        <footer className="flex justify-end gap-2 border-t border-line px-5 py-3">
          <Button data-testid={`${resource}-cancel-button`} onClick={onClose}>
            İptal
          </Button>
          <Button type="submit" variant="primary" data-testid={`${resource}-save-button`} disabled={submitting}>
            {submitting ? 'Kaydediliyor…' : submitLabel}
          </Button>
        </footer>
      </form>
    </Modal>
  )
}
