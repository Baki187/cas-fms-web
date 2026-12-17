import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'

const TOAST_DURATION_MS = 3000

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
    const timer = window.setTimeout(() => setToast(null), TOAST_DURATION_MS)
    return () => window.clearTimeout(timer)
  }, [toast])

  return (
    <ToastContext.Provider value={show}>
      {children}
      {toast && (
        <div
          data-testid="toast"
          role="status"
          className="fixed bottom-6 right-6 z-50 border border-accent bg-panel px-4 py-3 font-mono text-sm text-accent shadow-lg"
        >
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
