import { X } from 'lucide-react'
import Notice from './ui/Notice'

/** Genel hata mesajı (data-testid="error-banner"). Mesaj yoksa hiçbir şey çizilmez. */
export default function ErrorBanner({ message, onClose }: { message: string | null; onClose?: () => void }) {
  if (!message) return null
  return (
    <Notice tone="danger" testId="error-banner" role="alert" className="mb-4">
      <div className="flex items-start justify-between gap-4">
        <span>{message}</span>
        {onClose && (
          <button
            type="button"
            data-testid="error-banner-close"
            onClick={onClose}
            aria-label="Kapat"
            className="rounded-control p-0.5 hover:bg-danger/20"
          >
            <X aria-hidden size={18} />
          </button>
        )}
      </div>
    </Notice>
  )
}
