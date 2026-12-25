import type { ReactNode } from 'react'
import { Info, OctagonX, TriangleAlert } from 'lucide-react'

export type NoticeTone = 'info' | 'warn' | 'danger'

const TONES = {
  info: { icon: Info, box: 'border-line bg-panel text-muted' },
  warn: { icon: TriangleAlert, box: 'border-warn/50 bg-warn/10 text-warn' },
  danger: { icon: OctagonX, box: 'border-danger/50 bg-danger/10 text-danger' },
}

interface NoticeProps {
  tone: NoticeTone
  children: ReactNode
  testId?: string
  role?: 'alert' | 'status'
  as?: 'div' | 'li'
  className?: string
}

/** Bilgi / uyarı / hata satırı: ikon ve metin. */
export default function Notice({ tone, children, testId, role, as: Tag = 'div', className = '' }: NoticeProps) {
  const { icon: Icon, box } = TONES[tone]
  return (
    <Tag data-testid={testId} role={role} className={`flex items-start gap-2.5 rounded-panel border px-3 py-2 ${box} ${className}`}>
      <Icon aria-hidden size={18} className="mt-0.5 shrink-0" />
      <div className="min-w-0 flex-1 break-words">{children}</div>
    </Tag>
  )
}
