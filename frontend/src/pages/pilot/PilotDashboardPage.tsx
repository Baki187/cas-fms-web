import { Link } from 'react-router-dom'
import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashItem from '../../components/dashboard/DashItem'
import DashboardPage from '../../components/dashboard/DashboardPage'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import Panel from '../../components/ui/Panel'
import { formatLb } from '../../utils/format'

/** /pilot/dashboard — Pilot panosu (REQ-DASH-01, REQ-DASH-02). Bekleyen göreve tek tıkla gidilir (REQ-FLOW-05). */
export default function PilotDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.pilot}>
      {(data) => (
        <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
          <Panel title="İnceleme bekleyen görevler" testId="dash-pending-list" flush>
            {data.pendingMissions.length === 0 && (
              <p data-testid="dash-pending-empty" className="px-4 py-6 text-muted">
                İnceleme bekleyen görev yok.
              </p>
            )}
            <ul className="-mt-px">
              {data.pendingMissions.map((m) => (
                <DashItem
                  key={m.id}
                  large
                  to={`/pilot/missions/${m.id}`}
                  testId={`dash-pending-item-${m.id}`}
                  title={m.name}
                  badge={<MissionStatusBadge status={m.status} testId={`mission-status-${m.id}`} />}
                >
                  <span className="num text-muted">{m.aircraftTailNumber ?? '—'}</span>
                </DashItem>
              ))}
            </ul>
          </Panel>

          <div className="space-y-4">
            <DashGrid className="grid-cols-2">
              <DashCard
                name="pending-count"
                label="İnceleme bekleyen"
                value={data.pendingCount}
                tone={data.pendingCount > 0 ? 'warn' : 'muted'}
                to="/pilot/missions"
              />
              <DashCard
                name="approved-count"
                label="Onaylanan"
                value={data.approvedCount}
                tone={data.approvedCount > 0 ? 'ok' : 'muted'}
                to="/pilot/missions"
              />
            </DashGrid>

            <Panel title="Son onaylanan görev" flush>
              {data.lastApproved ? (
                <Link
                  to={`/pilot/missions/${data.lastApproved.id}`}
                  data-testid="dash-last-approved"
                  className="block px-4 py-3 hover:bg-inset focus-visible:-outline-offset-2"
                >
                  <span data-testid="dash-last-approved-name" className="block text-sub font-medium break-words">
                    {data.lastApproved.name}
                  </span>
                  <span className="mt-2 grid grid-cols-2 gap-4">
                    <span>
                      <span className="block text-small font-medium text-muted">BINGO</span>
                      <span data-testid="dash-last-approved-bingo" className="num text-gauge font-semibold text-ok">
                        {formatLb(data.lastApproved.bingoFuelLb)}
                      </span>
                    </span>
                    <span>
                      <span className="block text-small font-medium text-muted">JOKER</span>
                      <span data-testid="dash-last-approved-joker" className="num text-gauge font-semibold text-ok">
                        {formatLb(data.lastApproved.jokerFuelLb)}
                      </span>
                    </span>
                  </span>
                </Link>
              ) : (
                <p data-testid="dash-last-approved-empty" className="px-4 py-6 text-muted">
                  Henüz onaylanan görev yok.
                </p>
              )}
            </Panel>
          </div>
        </div>
      )}
    </DashboardPage>
  )
}
