import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { CircleCheck } from 'lucide-react'

const TOAST_DURATION_MS = 3000
const TICK_MS = 250

type ShowToast = (message: string) => void

const ToastContext = createContext<ShowToast | null>(null)

/** Başarı bildirimi. Aynı anda tek bildirim görünür; 3 sn sonra kaybolur (data-testid="toast"). */
export function ToastProvider({ children }: { children: ReactNode }) {
  // seq: aynı metin art arda gösterilse de zamanlayıcı yeniden başlasın
  const [toast, setToast] = useState<{ message: string; seq: number } | null>(null)

  const show = useCallback<ShowToast>((message) => {
    setToast((prev) => ({ message, seq: (prev?.seq ?? 0) + 1 }))
  }, [])

  useEffect(() => {
    if (!toast) return
    // Süre küçük adımlarla sayılır: sayfa donarsa (ör. 3D sahnenin ilk karesi) kaçan adımlar birikmez, donma
    // boyunca geçen süre bildirimin ömründen düşmez. Tek bir setTimeout donma biter bitmez bildirimi silerdi.
    let remaining = TOAST_DURATION_MS
    const timer = window.setInterval(() => {
      remaining -= TICK_MS
      if (remaining <= 0) setToast(null)
    }, TICK_MS)
    return () => window.clearInterval(timer)
  }, [toast])

  return (
    <ToastContext.Provider value={show}>
      {children}
      {toast && (
        <div
          data-testid="toast"
          role="status"
          // Eylem çubuğunun üstünde durur; altındaki butonlara tıklamayı engellemez
          className="pointer-events-none fixed right-6 bottom-24 z-50 flex animate-open items-center gap-2.5 rounded-control border border-ok/60 bg-panel px-4 py-3 text-ok"
        >
          <CircleCheck aria-hidden size={18} />
          {toast.message}
        </div>
      )}
    </ToastContext.Provider>
  )
}

export function useToast(): ShowToast {
  const context = useContext(ToastContext)
  if (!context) {
    throw new Error('useToast, ToastProvider içinde kullanılmalı')
  }
  return context
}
