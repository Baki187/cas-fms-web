import { LEVEL_BG, LEVEL_TEXT, ratioLevel } from './ratio'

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
  const { ratio, level } = ratioLevel(value, max)
  return (
    <div data-testid={testId} data-level={level}>
      <div className="mb-1 flex flex-wrap justify-between gap-x-4 text-small text-muted">
        <span className="font-medium">{label}</span>
        <span className="num">
          {caption} <span className={`ml-2 font-semibold ${LEVEL_TEXT[level]}`}>{ratio == null ? '—' : `%${Math.round(ratio * 100)}`}</span>
        </span>
      </div>
      <div className="h-2.5 w-full rounded-panel bg-inset">
        <div className={`h-full rounded-panel ${LEVEL_BG[level]}`} style={{ width: `${Math.min(100, (ratio ?? 0) * 100)}%` }} />
      </div>
    </div>
  )
}
