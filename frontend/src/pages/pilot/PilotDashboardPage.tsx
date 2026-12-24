import { Link } from 'react-router-dom'
import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashboardPage from '../../components/dashboard/DashboardPage'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import Panel from '../../components/mission/Panel'
import { formatLb } from '../../utils/format'

/** /pilot/dashboard — Pilot panosu (REQ-DASH-01, REQ-DASH-02). Bekleyen göreve tek tıkla gidilir (REQ-FLOW-05). */
export default function PilotDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.pilot}>
      {(data) => (
        <>
          <DashGrid>
            <DashCard
              name="pending-count"
              label="İnceleme bekleyen görev"
              value={data.pendingCount}
              tone={data.pendingCount > 0 ? 'warn' : 'muted'}
              to="/pilot/missions"
            />
            <DashCard name="approved-count" label="Onaylanan görev" value={data.approvedCount} to="/pilot/missions" />
          </DashGrid>

          <div className="grid gap-6 xl:grid-cols-2">
            <Panel title="İnceleme Bekleyen Görevler" testId="dash-pending-list">
              {data.pendingMissions.length === 0 && (
                <p data-testid="dash-pending-empty" className="text-sm text-muted">
                  İnceleme bekleyen görev yok.
                </p>
              )}
              <ul>
                {data.pendingMissions.map((m) => (
                  <li key={m.id} className="border-b border-line last:border-b-0">
                    <Link
                      to={`/pilot/missions/${m.id}`}
                      data-testid={`dash-pending-item-${m.id}`}
                      className="flex items-center justify-between gap-4 px-2 py-2 text-sm hover:bg-bg"
                    >
                      <span className="min-w-0">
                        <span className="block font-bold break-words text-accent">{m.name}</span>
                        <span className="font-mono text-xs text-muted">{m.aircraftTailNumber ?? '—'}</span>
                      </span>
                      <span className="shrink-0">
                        <MissionStatusBadge status={m.status} testId={`mission-status-${m.id}`} />
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            </Panel>

            <Panel title="Son Onaylanan Görev">
              {data.lastApproved ? (
                <Link
                  to={`/pilot/missions/${data.lastApproved.id}`}
                  data-testid="dash-last-approved"
                  className="block px-2 py-2 hover:bg-bg"
                >
                  <span data-testid="dash-last-approved-name" className="block font-bold break-words text-accent">
                    {data.lastApproved.name}
                  </span>
                  <span className="mt-3 flex flex-wrap gap-8">
                    <span>
                      <span className="block text-xs uppercase tracking-wider text-muted">BINGO</span>
                      <span data-testid="dash-last-approved-bingo" className="font-mono text-2xl font-bold text-accent">
                        {formatLb(data.lastApproved.bingoFuelLb)}
                      </span>
                    </span>
                    <span>
                      <span className="block text-xs uppercase tracking-wider text-muted">JOKER</span>
                      <span data-testid="dash-last-approved-joker" className="font-mono text-2xl font-bold text-accent">
                        {formatLb(data.lastApproved.jokerFuelLb)}
                      </span>
                    </span>
                  </span>
                </Link>
              ) : (
                <p data-testid="dash-last-approved-empty" className="text-sm text-muted">
                  Henüz onaylanan görev yok.
                </p>
              )}
            </Panel>
          </div>
        </>
      )}
    </DashboardPage>
  )
}
