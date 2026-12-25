import type { ReactNode } from 'react'

const SIZES = { md: 'text-value', lg: 'text-gauge' }

interface ReadoutProps {
  label: string
  value: ReactNode
  testId: string
  size?: keyof typeof SIZES
  className?: string
  /** Değerin rengi; varsayılan nötr. */
  tone?: string
}

/** Gösterge kutusu: etiket ve değer. Bir <dl> içinde kullanılır. */
export default function Readout({ label, value, testId, size = 'md', tone = 'text-fg', className = '' }: ReadoutProps) {
  return (
    <div className={`rounded-panel bg-inset px-3 py-2 ${className}`}>
      <dt className="text-small font-medium text-muted">{label}</dt>
      <dd data-testid={testId} className={`num font-semibold whitespace-nowrap ${SIZES[size]} ${tone}`}>
        {value}
      </dd>
    </div>
  )
}
