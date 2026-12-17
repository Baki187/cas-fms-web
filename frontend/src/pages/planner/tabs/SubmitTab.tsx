import { useState } from 'react'
import ReviewHistory from '../../../components/mission/ReviewHistory'
import Panel from '../../../components/mission/Panel'
import { btnPrimary } from '../../../components/ui'
import { EDITABLE_STATUSES } from '../../../types/mission'
import type { Calculation, MissionDetail, Pilot, Review } from '../../../types/mission'
import { isNotAfter } from '../../../utils/format'

/**
 * Gönderim koşulları — backend MissionFlowService.submit ile AYNI sıra (K1..K5).
 * İstemci yalnızca gösterir; son karar backend'in (422 → error-banner).
 */
export function submitChecks(mission: MissionDetail, latest: Calculation | null, activePilots: Pilot[]) {
  return [
    { label: 'Görev gönderilebilir durumda (Taslak veya Revizyon İstendi)', ok: EDITABLE_STATUSES.includes(mission.status) },
    { label: 'Aktif bir pilot atanmış', ok: mission.pilot != null && activePilots.some((p) => p.id === mission.pilot!.id) },
    { label: 'Görev hesaplanmış', ok: latest != null },
    { label: 'Son hesap UYGUN', ok: latest != null && latest.feasible },
    {
      label: 'Son hesaptan sonra değişiklik yapılmamış',
      ok: latest != null && isNotAfter(mission.updatedAt, latest.calculatedAt),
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
}

/** Pilota gönder (REQ-FLOW-01) + inceleme geçmişi. */
export default function SubmitTab({ mission, latest, pilots, reviews, hasUnsaved, onSubmit }: SubmitTabProps) {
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
    <div className="space-y-4">
      <Panel title="Gönderim Koşulları">
        <ol className="space-y-2">
          {checks.map((check, i) => (
            <li
              key={check.label}
              data-testid={`submit-check-${i + 1}`}
              data-ok={check.ok ? 'true' : 'false'}
              className="flex items-center gap-3 text-sm"
            >
              <span
                className={`flex h-6 w-6 shrink-0 items-center justify-center border font-mono font-bold ${
                  check.ok ? 'border-accent text-accent' : 'border-danger text-danger'
                }`}
              >
                {check.ok ? '✓' : '✗'}
              </span>
              <span className={check.ok ? 'text-fg' : 'text-muted'}>
                {i + 1}. {check.label}
              </span>
            </li>
          ))}
        </ol>
        {hasUnsaved && (
          <p data-testid="submit-unsaved-warning" className="mt-3 text-sm text-warn">
            Kaydedilmemiş değişiklikler var; gönderilen görev kayıtlı hâlidir.
          </p>
        )}
        <div className="mt-4 flex justify-end">
          <button
            type="button"
            data-testid="submit-button"
            disabled={!allOk || submitting}
            onClick={submit}
            className={`${btnPrimary} px-6 py-2 text-sm`}
          >
            {submitting ? 'Gönderiliyor…' : 'Pilota Gönder'}
          </button>
        </div>
      </Panel>

      <div>
        <h2 className="mb-2 font-mono text-xs font-bold uppercase tracking-widest text-muted">İnceleme Geçmişi</h2>
        <ReviewHistory reviews={reviews} loading={reviews === null} />
      </div>
    </div>
  )
}
