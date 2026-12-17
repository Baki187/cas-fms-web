import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { catalogApi, pilotApi } from '../../api/missions'
import Page from '../../components/Page'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import { useApiData } from '../../hooks/useApiData'
import type { MissionSummary } from '../../types/mission'

interface MissionCard extends MissionSummary {
  aircraftTypeName: string | null
  plannerName: string | null
}

/** Özette uçak tipi ve planlamacı yok: tip katalogdan, planlamacı görev detayından tamamlanır. */
async function loadCards(): Promise<MissionCard[]> {
  const [missions, aircraft] = await Promise.all([pilotApi.list(), catalogApi.aircraft()])
  const typeByTail = new Map(aircraft.map((a) => [a.tailNumber, a.aircraftTypeName]))
  const details = await Promise.all(missions.map((m) => pilotApi.get(m.id)))
  return missions.map((m, i) => ({
    ...m,
    aircraftTypeName: m.aircraftTailNumber ? (typeByTail.get(m.aircraftTailNumber) ?? null) : null,
    plannerName: details[i].mission.plannerName,
  }))
}

/** /pilot/missions — pilota atanmış ve gönderilmiş görevler (REQ-FLOW-02). Karta tek tıkla detay (REQ-FLOW-05). */
export default function PilotMissionListPage() {
  const loader = useCallback(loadCards, [])
  const { data, loading, error } = useApiData(loader)

  return (
    <Page title="Görevlerim" error={error}>
      {loading && !data && <p className="font-mono text-xs text-muted">YÜKLENİYOR…</p>}
      {data?.length === 0 && (
        <p data-testid="pilot-mission-empty" className="border border-line bg-panel px-4 py-8 text-center text-muted">
          Size atanmış görev yok.
        </p>
      )}
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {data?.map((m) => (
          <Link
            key={m.id}
            to={`/pilot/missions/${m.id}`}
            data-testid={`pilot-mission-card-${m.id}`}
            className={`block border bg-panel p-5 hover:border-accent ${
              m.status === 'PENDING_REVIEW' ? 'border-warn' : 'border-line'
            }`}
          >
            <div className="mb-3 flex items-start justify-between gap-3">
              <h2 className="font-mono text-lg font-bold text-fg">{m.name}</h2>
              <MissionStatusBadge status={m.status} testId={`mission-status-${m.id}`} />
            </div>
            <dl className="space-y-1 text-sm">
              <div className="flex gap-2">
                <dt className="w-24 text-muted">Uçak</dt>
                <dd>
                  <span className="font-mono">{m.aircraftTailNumber ?? '—'}</span>
                  {m.aircraftTypeName && <span className="text-muted"> — {m.aircraftTypeName}</span>}
                </dd>
              </div>
              <div className="flex gap-2">
                <dt className="w-24 text-muted">Planlamacı</dt>
                <dd>{m.plannerName ?? '—'}</dd>
              </div>
            </dl>
          </Link>
        ))}
      </div>
    </Page>
  )
}
