import { Link } from 'react-router-dom'
import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashboardPage from '../../components/dashboard/DashboardPage'
import Panel from '../../components/mission/Panel'
import StatusBadge from '../../components/StatusBadge'
import { kebab } from '../../components/ui'
import { MISSION_STATUS_LABELS, MISSION_STATUS_TONES } from '../../types/mission'
import type { MissionStatus } from '../../types/mission'
import { formatDateTime } from '../../utils/format'

const STATUSES: MissionStatus[] = ['DRAFT', 'PENDING_REVIEW', 'REVISION_REQUESTED', 'APPROVED']

/** /planner/dashboard — Planlamacı panosu (REQ-DASH-01, REQ-DASH-02). Çubuklar durumun toplam içindeki payıdır. */
export default function PlannerDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.planner}>
      {(data) => {
        const total = STATUSES.reduce((sum, status) => sum + data.statusCounts[status], 0)
        return (
          <>
            <DashGrid>
              {STATUSES.map((status) => (
                <DashCard
                  key={status}
                  name={`missions-${kebab(status).replace('_', '-')}`}
                  label={MISSION_STATUS_LABELS[status]}
                  value={data.statusCounts[status]}
                  tone={MISSION_STATUS_TONES[status]}
                  share={total === 0 ? 0 : data.statusCounts[status] / total}
                  to="/planner/missions"
                />
              ))}
            </DashGrid>

            <div className="grid gap-6 xl:grid-cols-2">
              <Panel title="Revizyon Bekleyen Görevler" testId="dash-revision-list">
                {data.revisionMissions.length === 0 && (
                  <p data-testid="dash-revision-empty" className="text-sm text-muted">
                    Revizyon bekleyen görev yok.
                  </p>
                )}
                <ul>
                  {data.revisionMissions.map((m) => (
                    <li key={m.id} className="border-b border-line last:border-b-0">
                      <Link
                        to={`/planner/missions/${m.id}`}
                        data-testid={`dash-revision-item-${m.id}`}
                        className="block px-2 py-2 text-sm hover:bg-bg"
                      >
                        <span className="font-bold text-accent">{m.name}</span>
                        <span className="block break-words text-warn">{m.note ?? '—'}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </Panel>

              <Panel title="Son Hesaplar" testId="dash-calc-list">
                {data.recentCalculations.length === 0 && (
                  <p data-testid="dash-calc-empty" className="text-sm text-muted">
                    Henüz hesap yok.
                  </p>
                )}
                <ul>
                  {data.recentCalculations.map((c) => (
                    <li key={c.id} className="border-b border-line last:border-b-0">
                      <Link
                        to={`/planner/missions/${c.missionId}`}
                        data-testid={`dash-calc-item-${c.id}`}
                        data-feasible={c.feasible ? 'true' : 'false'}
                        className="flex items-center justify-between gap-4 px-2 py-2 text-sm hover:bg-bg"
                      >
                        <span className="min-w-0">
                          <span className="block break-words">{c.missionName}</span>
                          <span className="font-mono text-[11px] text-muted">{formatDateTime(c.calculatedAt)}</span>
                        </span>
                        <span className="shrink-0">
                          <StatusBadge label={c.feasible ? 'UYGUN' : 'UYGUN DEĞİL'} tone={c.feasible ? 'ok' : 'danger'} />
                        </span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </Panel>
            </div>
          </>
        )
      }}
    </DashboardPage>
  )
}
