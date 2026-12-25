import type { ReactNode } from 'react'

/** Sayfanın altında sabit duran eylem çubuğu. Uzun bir kapsayıcının doğrudan ve son çocuğu olmalıdır; index.css kaydırma payını ayarlar. */
export default function ActionBar({ children, testId }: { children: ReactNode; testId?: string }) {
  return (
    <div data-testid={testId} className="action-bar sticky bottom-0 z-20 -mx-6 mt-6 -mb-6 border-t border-control bg-panel px-6 py-3">
      {children}
    </div>
  )
}
