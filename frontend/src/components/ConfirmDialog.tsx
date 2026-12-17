import Modal from './Modal'
import { btnDanger, btnPrimary, btnSecondary } from './ui'

interface ConfirmDialogProps {
  title: string
  message: string
  confirmLabel?: string
  busy?: boolean
  /** Onay butonunun rengi: geri alınamaz/yıkıcı işlem → danger (varsayılan), olumlu işlem → primary. */
  tone?: 'danger' | 'primary'
  /** Pilot ekranı: en az 48 px yüksekliğinde butonlar. */
  large?: boolean
  onConfirm: () => void
  onCancel: () => void
}

/** Geri alınamaz işlemler için onay penceresi (confirm-dialog, confirm-yes, confirm-no). */
export default function ConfirmDialog({
  title,
  message,
  confirmLabel = 'Evet',
  busy = false,
  tone = 'danger',
  large = false,
  onConfirm,
  onCancel,
}: ConfirmDialogProps) {
  const size = large ? 'min-h-12 px-6 text-sm' : ''
  return (
    <Modal title={title} testId="confirm-dialog" onClose={onCancel} width="max-w-md">
      <p data-testid="confirm-message" className="px-5 py-4 text-sm text-fg">
        {message}
      </p>
      <footer className="flex justify-end gap-2 border-t border-line px-5 py-3">
        <button type="button" data-testid="confirm-no" onClick={onCancel} className={`${btnSecondary} ${size}`}>
          Vazgeç
        </button>
        <button type="button" data-testid="confirm-yes" onClick={onConfirm} disabled={busy} className={`${tone === 'primary' ? btnPrimary : btnDanger} ${size}`}>
          {busy ? 'İşleniyor…' : confirmLabel}
        </button>
      </footer>
    </Modal>
  )
}
