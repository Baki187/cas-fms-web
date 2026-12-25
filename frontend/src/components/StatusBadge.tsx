import { Circle, CircleCheck, OctagonX, TriangleAlert } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'

export type BadgeTone = 'ok' | 'warn' | 'danger' | 'muted'

const TONES: Record<BadgeTone, { classes: string; icon: LucideIcon }> = {
  ok: { classes: 'bg-ok/12 text-ok', icon: CircleCheck },
  warn: { classes: 'bg-warn/12 text-warn', icon: TriangleAlert },
  danger: { classes: 'bg-danger/12 text-danger', icon: OctagonX },
  muted: { classes: 'bg-muted/12 text-fg', icon: Circle },
}

interface StatusBadgeProps {
  label: string
  tone: BadgeTone
  icon?: LucideIcon
  testId?: string
}

/** Durum rozeti (Aktif / Askıda, görev durumları vb.): anlam renkte değil, ikon ve metindedir. */
export default function StatusBadge({ label, tone, icon, testId }: StatusBadgeProps) {
  const Icon = icon ?? TONES[tone].icon
  return (
    <span
      data-testid={testId}
      data-tone={tone}
      className={`inline-flex items-center gap-1.5 rounded-full py-0.5 pr-2.5 pl-2 font-display text-small font-semibold whitespace-nowrap ${TONES[tone].classes}`}
    >
      <Icon aria-hidden size={14} strokeWidth={2.25} />
      {label}
    </span>
  )
}

/** Hesap kararı rozeti. */
export function FeasibleBadge({ feasible, testId }: { feasible: boolean; testId?: string }) {
  return <StatusBadge label={feasible ? 'UYGUN' : 'UYGUN DEĞİL'} tone={feasible ? 'ok' : 'danger'} testId={testId} />
}
