interface RatioBarProps {
  testId: string
  label: string
  value: number | null
  max: number | null
  /** Örn. "27.450 lb / 42.000 lb" */
  caption: string
}

/** Değer / sınır çubuğu: %90 üstü amber, %100 üstü kırmızı. */
export default function RatioBar({ testId, label, value, max, caption }: RatioBarProps) {
  const ratio = value != null && max != null && max > 0 ? value / max : null
  const level = ratio == null ? 'none' : ratio > 1 ? 'danger' : ratio > 0.9 ? 'warn' : 'ok'
  const color = { none: 'bg-line', ok: 'bg-accent', warn: 'bg-warn', danger: 'bg-danger' }[level]
  const textColor = { none: 'text-muted', ok: 'text-accent', warn: 'text-warn', danger: 'text-danger' }[level]

  return (
    <div data-testid={testId} data-level={level}>
      <div className="mb-1 flex justify-between text-xs uppercase tracking-wider text-muted">
        <span>{label}</span>
        <span className={`font-mono ${textColor}`}>{ratio == null ? '—' : `%${Math.round(ratio * 100)}`}</span>
      </div>
      <div className="h-3 w-full border border-line bg-bg">
        <div className={`h-full ${color}`} style={{ width: `${Math.min(100, (ratio ?? 0) * 100)}%` }} />
      </div>
      <div className="mt-1 text-right font-mono text-xs text-muted">{caption}</div>
    </div>
  )
}
