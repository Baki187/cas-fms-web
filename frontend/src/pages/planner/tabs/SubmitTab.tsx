import { useState } from 'react'
import { ChevronRight, CircleCheck, CircleX, Send } from 'lucide-react'
import ReviewHistory from '../../../components/mission/ReviewHistory'
import Button from '../../../components/ui/Button'
import Notice from '../../../components/ui/Notice'
import Panel from '../../../components/ui/Panel'
import { EDITABLE_STATUSES } from '../../../types/mission'
import type { Calculation, MissionDetail, Pilot, Review } from '../../../types/mission'
import { isNotAfter } from '../../../utils/format'

/** Eksik koşulun giderildiği sekme. */
export type FixTab = 'general' | 'calc'
const FIX_LABELS: Record<FixTab, string> = { general: 'Genel sekmesine git', calc: 'Hesap sekmesine git' }

interface SubmitCheck {
  label: string
  ok: boolean
  /** Koşul sağlanmıyorsa gidilecek sekme; durum koşulunda düzeltilecek bir yer yoktur. */
  fix?: FixTab
}

/**
 * Gönderim koşulları — backend MissionFlowService.submit ile AYNI sıra (K1..K5).
 * İstemci yalnızca gösterir; son karar backend'in (422 → error-banner).
 */
export function submitChecks(mission: MissionDetail, latest: Calculation | null, activePilots: Pilot[]): SubmitCheck[] {
  return [
    { label: 'Görev gönderilebilir durumda (Taslak veya Revizyon İstendi)', ok: EDITABLE_STATUSES.includes(mission.status) },
    {
      label: 'Aktif bir pilot atanmış',
      ok: mission.pilot != null && activePilots.some((p) => p.id === mission.pilot!.id),
      fix: 'general',
    },
    { label: 'Görev hesaplanmış', ok: latest != null, fix: 'calc' },
    { label: 'Son hesap UYGUN', ok: latest != null && latest.feasible, fix: 'calc' },
    {
      label: 'Son hesaptan sonra değişiklik yapılmamış',
      ok: latest != null && isNotAfter(mission.updatedAt, latest.calculatedAt),
      fix: 'calc',
    },
  ]
}

interface SubmitTabProps {
  mission: MissionDetail
  latest: Calculation | null
  pilots: Pilot[]
  reviews: Review[] | null
  hasUnsaved: boolean
  onSubmit: () => Promise<void>
  /** Eksik koşula tıklanınca ilgili sekmeyi açar. */
  onGoTo: (tab: FixTab) => void
}

/** Pilota gönder (REQ-FLOW-01) + inceleme geçmişi. */
export default function SubmitTab({ mission, latest, pilots, reviews, hasUnsaved, onSubmit, onGoTo }: SubmitTabProps) {
  const [submitting, setSubmitting] = useState(false)
  const checks = submitChecks(mission, latest, pilots)
  const allOk = checks.every((c) => c.ok)

  async function submit() {
    setSubmitting(true)
    try {
      await onSubmit()
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="grid items-start gap-4 xl:grid-cols-2">
      <Panel title="Gönderim koşulları">
        <ol className="divide-y divide-line border-y border-line">
          {checks.map((check, i) => {
            const { fix } = check
            const Icon = check.ok ? CircleCheck : CircleX
            const text = (
              <>
                <Icon aria-hidden size={20} className={`shrink-0 ${check.ok ? 'text-ok' : 'text-danger'}`} />
                <span className="flex-1">
                  {i + 1}. {check.label}
                  <span className="sr-only">{check.ok ? ' (tamam)' : ' (eksik)'}</span>
                </span>
              </>
            )
            return (
              <li key={check.label} data-testid={`submit-check-${i + 1}`} data-ok={check.ok ? 'true' : 'false'}>
                {!check.ok && fix ? (
                  <button
                    type="button"
                    data-testid={`submit-goto-${i + 1}`}
                    onClick={() => onGoTo(fix)}
                    className="flex min-h-11 w-full items-center gap-3 px-1 py-2 text-left hover:bg-inset"
                  >
                    {text}
                    <span className="inline-flex shrink-0 items-center gap-1 font-medium text-action">
                      {FIX_LABELS[fix]}
                      <ChevronRight aria-hidden size={16} />
                    </span>
                  </button>
                ) : (
                  <div className="flex min-h-11 items-center gap-3 px-1 py-2">{text}</div>
                )}
              </li>
            )
          })}
        </ol>
        {hasUnsaved && (
          <Notice tone="warn" testId="submit-unsaved-warning" className="mt-4">
            Kaydedilmemiş değişiklikler var; gönderilen görev kayıtlı hâlidir.
          </Notice>
        )}
        <div className="mt-4 flex justify-end">
          <Button variant="primary" size="lg" icon={Send} data-testid="submit-button" disabled={!allOk || submitting} onClick={submit}>
            {submitting ? 'Gönderiliyor…' : 'Pilota gönder'}
          </Button>
        </div>
      </Panel>

      <Panel title="İnceleme geçmişi" flush className="min-w-0">
        <ReviewHistory reviews={reviews} loading={reviews === null} />
      </Panel>
    </div>
  )
}
