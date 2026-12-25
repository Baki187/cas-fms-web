import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { catalogApi, pilotApi } from '../../api/missions'
import Page from '../../components/Page'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import { FeasibleBadge } from '../../components/StatusBadge'
import EmptyState from '../../components/ui/EmptyState'
import Loading from '../../components/ui/Loading'
import { useApiData } from '../../hooks/useApiData'
import type { MissionSummary } from '../../types/mission'
import { formatLb } from '../../utils/format'

interface MissionCard extends MissionSummary {
  aircraftTypeName: string | null
  plannerName: string | null
  /** Son hesabın kararı ve BINGO yakıtı; hesap yoksa null. */
  feasible: boolean | null
  bingoFuelLb: number | null
}

/** Özette uçak tipi ve planlamacı yok: tip katalogdan, planlamacı ve hesap görev detayından tamamlanır. İnceleme bekleyenler önce gelir. */
async function loadCards(): Promise<MissionCard[]> {
  const [missions, aircraft] = await Promise.all([pilotApi.list(), catalogApi.aircraft()])
  const typeByTail = new Map(aircraft.map((a) => [a.tailNumber, a.aircraftTypeName]))
  const details = await Promise.all(missions.map((m) => pilotApi.get(m.id)))
  const cards = missions.map((m, i) => ({
    ...m,
    aircraftTypeName: m.aircraftTailNumber ? (typeByTail.get(m.aircraftTailNumber) ?? null) : null,
    plannerName: details[i].mission.plannerName,
    feasible: details[i].latestCalculation?.feasible ?? null,
    bingoFuelLb: details[i].latestCalculation?.bingoFuelLb ?? null,
  }))
  const waiting = (m: MissionCard) => (m.status === 'PENDING_REVIEW' ? 0 : 1)
  return cards.sort((a, b) => waiting(a) - waiting(b))
}

/** /pilot/missions — pilota atanmış ve gönderilmiş görevler (REQ-FLOW-02). Karta tek tıkla detay (REQ-FLOW-05). */
export default function PilotMissionListPage() {
  const loader = useCallback(loadCards, [])
  const { data, loading, error } = useApiData(loader)

  return (
    <Page title="Görevlerim" error={error}>
      {loading && !data && <Loading />}
      {data?.length === 0 && (
        <div className="rounded-panel border border-line bg-panel">
          <EmptyState testId="pilot-mission-empty">Size atanmış görev yok.</EmptyState>
        </div>
      )}
      <div className="grid gap-4 md:grid-cols-2 min-[1600px]:grid-cols-3">
        {data?.map((m) => (
          <Link
            key={m.id}
            to={`/pilot/missions/${m.id}`}
            data-testid={`pilot-mission-card-${m.id}`}
            className={`block rounded-panel border bg-panel p-4 transition-colors duration-150 hover:border-action ${
              m.status === 'PENDING_REVIEW' ? 'border-warn/60' : 'border-line'
            }`}
          >
            <div className="flex items-start justify-between gap-3">
              <h2 className="min-w-0 font-display text-value font-semibold break-words">{m.name}</h2>
              <MissionStatusBadge status={m.status} testId={`mission-status-${m.id}`} />
            </div>
            <p className="mt-1 text-muted">
              <span className="num font-semibold text-fg">{m.aircraftTailNumber ?? '—'}</span>
              {m.aircraftTypeName && <span className="ml-2">{m.aircraftTypeName}</span>}
            </p>
            <p className="text-muted">Planlamacı: {m.plannerName ?? '—'}</p>
            {m.feasible != null && (
              <div className="mt-3 flex items-center justify-between gap-4 border-t border-line pt-3">
                <FeasibleBadge feasible={m.feasible} testId={`pilot-mission-result-${m.id}`} />
                <span className="text-small text-muted">
                  BINGO{' '}
                  <span data-testid={`pilot-mission-bingo-${m.id}`} className="num ml-1 text-value font-semibold text-fg">
                    {formatLb(m.bingoFuelLb)}
                  </span>
                </span>
              </div>
            )}
          </Link>
        ))}
      </div>
    </Page>
  )
}
