import Modal from './Modal'
import Button from './ui/Button'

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
  const size = large ? 'xl' : 'md'
  return (
    <Modal title={title} testId="confirm-dialog" onClose={onCancel} width="max-w-md">
      <p data-testid="confirm-message" className="px-5 py-4 break-words">
        {message}
      </p>
      <footer className="flex justify-end gap-2 border-t border-line px-5 py-3">
        <Button data-testid="confirm-no" onClick={onCancel} size={size}>
          Vazgeç
        </Button>
        <Button
          data-testid="confirm-yes"
          onClick={onConfirm}
          disabled={busy}
          variant={tone === 'primary' ? 'primary' : 'danger-solid'}
          size={size}
        >
          {busy ? 'İşleniyor…' : confirmLabel}
        </Button>
      </footer>
    </Modal>
  )
}
