/** Genel hata mesajı (data-testid="error-banner"). Mesaj yoksa hiçbir şey çizilmez. */
export default function ErrorBanner({ message, onClose }: { message: string | null; onClose?: () => void }) {
  if (!message) return null
  return (
    <div
      data-testid="error-banner"
      role="alert"
      className="mb-4 flex items-start justify-between gap-4 border border-danger bg-danger/10 px-3 py-2 text-sm text-danger"
    >
      <span>{message}</span>
      {onClose && (
        <button
          type="button"
          data-testid="error-banner-close"
          onClick={onClose}
          aria-label="Kapat"
          className="font-mono text-xs hover:text-fg"
        >
          ✕
        </button>
      )}
    </div>
  )
}
