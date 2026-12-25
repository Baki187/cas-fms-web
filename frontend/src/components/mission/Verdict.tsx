import { CircleCheck, History, OctagonX } from 'lucide-react'

interface VerdictProps {
  testId: string
  feasible: boolean
  /** Görev hesaptan sonra değiştiyse karar geçerli değildir: yeşil yerine nötr gösterilir. */
  stale?: boolean
}

/** Hesap kararı: UYGUN / UYGUN DEĞİL. */
export default function Verdict({ testId, feasible, stale = false }: VerdictProps) {
  const Icon = stale ? History : feasible ? CircleCheck : OctagonX
  const tone = stale ? 'bg-inset text-muted' : feasible ? 'bg-ok/12 text-ok' : 'bg-danger/12 text-danger'
  return (
    <div className={`inline-flex shrink-0 items-center gap-3 rounded-panel px-4 py-2 ${tone}`}>
      <Icon aria-hidden size={30} strokeWidth={2} />
      <span
        data-testid={testId}
        data-feasible={feasible ? 'true' : 'false'}
        data-stale={stale ? 'true' : 'false'}
        className="font-display text-gauge font-semibold whitespace-nowrap"
      >
        {feasible ? 'UYGUN' : 'UYGUN DEĞİL'}
      </span>
    </div>
  )
}
