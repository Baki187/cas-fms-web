import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashItem from '../../components/dashboard/DashItem'
import DashboardPage from '../../components/dashboard/DashboardPage'
import { FeasibleBadge } from '../../components/StatusBadge'
import Panel from '../../components/ui/Panel'
import { kebab } from '../../components/ui/styles'
import { MISSION_STATUS_LABELS, missionStatusTone } from '../../types/mission'
import type { MissionStatus } from '../../types/mission'
import { formatDateTime } from '../../utils/format'

/** Planlamacıdan eylem bekleyen durumlar önce. */
const STATUSES: MissionStatus[] = ['REVISION_REQUESTED', 'DRAFT', 'PENDING_REVIEW', 'APPROVED']

/** /planner/dashboard — Planlamacı panosu (REQ-DASH-01, REQ-DASH-02). Çubuklar durumun toplam içindeki payıdır. */
export default function PlannerDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.planner}>
      {(data) => {
        const total = STATUSES.reduce((sum, status) => sum + data.statusCounts[status], 0)
        return (
          <div className="space-y-4">
            <DashGrid className="grid-cols-4">
              {STATUSES.map((status) => (
                <DashCard
                  key={status}
                  name={`missions-${kebab(status).replace('_', '-')}`}
                  label={MISSION_STATUS_LABELS[status]}
                  value={data.statusCounts[status]}
                  tone={data.statusCounts[status] === 0 ? 'muted' : missionStatusTone(status)}
                  share={total === 0 ? 0 : data.statusCounts[status] / total}
                  to="/planner/missions"
                />
              ))}
            </DashGrid>

            <div className="grid items-start gap-4 xl:grid-cols-2">
              <Panel title="Revizyon bekleyen görevler" testId="dash-revision-list" flush>
                {data.revisionMissions.length === 0 && (
                  <p data-testid="dash-revision-empty" className="px-4 py-6 text-muted">
                    Revizyon bekleyen görev yok.
                  </p>
                )}
                <ul className="-mt-px">
                  {data.revisionMissions.map((m) => (
                    <DashItem key={m.id} to={`/planner/missions/${m.id}`} testId={`dash-revision-item-${m.id}`} title={m.name}>
                      <span className="block break-words text-warn">{m.note ?? '—'}</span>
                    </DashItem>
                  ))}
                </ul>
              </Panel>

              <Panel title="Son hesaplar" testId="dash-calc-list" flush>
                {data.recentCalculations.length === 0 && (
                  <p data-testid="dash-calc-empty" className="px-4 py-6 text-muted">
                    Henüz hesap yok.
                  </p>
                )}
                <ul className="-mt-px">
                  {data.recentCalculations.map((c) => (
                    <DashItem
                      key={c.id}
                      to={`/planner/missions/${c.missionId}`}
                      testId={`dash-calc-item-${c.id}`}
                      title={c.missionName}
                      feasible={c.feasible}
                      badge={<FeasibleBadge feasible={c.feasible} />}
                    >
                      <span className="num text-small text-muted">{formatDateTime(c.calculatedAt)}</span>
                    </DashItem>
                  ))}
                </ul>
              </Panel>
            </div>
          </div>
        )
      }}
    </DashboardPage>
  )
}
