export type BadgeTone = 'ok' | 'warn' | 'danger' | 'muted'

const TONE_CLASSES: Record<BadgeTone, string> = {
  ok: 'border-accent/60 text-accent',
  warn: 'border-warn/60 text-warn',
  danger: 'border-danger/60 text-danger',
  muted: 'border-line text-muted',
}

/** Durum rozeti (Aktif / Askıda, görev durumları vb.). */
export default function StatusBadge({ label, tone, testId }: { label: string; tone: BadgeTone; testId?: string }) {
  return (
    <span
      data-testid={testId}
      data-tone={tone}
      className={`inline-block border px-2 py-0.5 font-mono text-[11px] font-bold uppercase tracking-wider ${TONE_CLASSES[tone]}`}
    >
      {label}
    </span>
  )
}
