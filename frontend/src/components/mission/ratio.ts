export type RatioLevel = 'none' | 'ok' | 'warn' | 'danger'

/** Değer / sınır: %90 üstü dikkat, %100 üstü tehlike. */
export function ratioLevel(value: number | null, max: number | null): { ratio: number | null; level: RatioLevel } {
  const ratio = value != null && max != null && max > 0 ? value / max : null
  return { ratio, level: ratio == null ? 'none' : ratio > 1 ? 'danger' : ratio > 0.9 ? 'warn' : 'ok' }
}

export const LEVEL_BG: Record<RatioLevel, string> = { none: 'bg-line', ok: 'bg-ok', warn: 'bg-warn', danger: 'bg-danger' }
export const LEVEL_TEXT: Record<RatioLevel, string> = { none: 'text-muted', ok: 'text-ok', warn: 'text-warn', danger: 'text-danger' }
