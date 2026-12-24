import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashboardPage from '../../components/dashboard/DashboardPage'
import RecentAuditLogs from '../../components/dashboard/RecentAuditLogs'
import { kebab } from '../../components/ui'
import { ROLE_LABELS } from '../../types/auth'
import type { Role } from '../../types/auth'

/** Rolün kullanıcılarının yönetildiği sayfa. */
const USERS_PAGE: Record<Role, string> = {
  SUPER_ADMIN: '/super-admin/admins',
  ADMIN: '/super-admin/admins',
  PLANNER: '/admin/users',
  PILOT: '/admin/users',
}

/** /super-admin/dashboard — Süper Yönetici panosu (REQ-DASH-01, REQ-DASH-02). */
export default function SuperAdminDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.superAdmin}>
      {(data) => (
        <>
          <DashGrid>
            {data.userCounts.map(({ role, active, suspended }) => {
              const name = `users-${kebab(role).replace('_', '-')}`
              return (
                <DashCard key={role} name={name} label={`${ROLE_LABELS[role]} (aktif)`} value={active} to={USERS_PAGE[role]}>
                  Askıda:{' '}
                  <span
                    data-testid={`dash-card-${name}-suspended`}
                    className={`font-mono font-bold ${suspended > 0 ? 'text-danger' : ''}`}
                  >
                    {suspended}
                  </span>
                </DashCard>
              )
            })}
            <DashCard
              name="maintenance"
              label="Bakım modu"
              value={data.maintenanceMode ? 'Açık' : 'Kapalı'}
              tone={data.maintenanceMode ? 'warn' : 'muted'}
              to="/super-admin/settings"
            />
            <DashCard
              name="announcement"
              label="Sistem duyurusu"
              value={data.announcementActive ? 'Yayında' : 'Kapalı'}
              tone={data.announcementActive ? 'warn' : 'muted'}
              to="/super-admin/settings"
            >
              {data.announcementText && <span className="break-words">{data.announcementText}</span>}
            </DashCard>
          </DashGrid>
          <RecentAuditLogs logs={data.recentAuditLogs} />
        </>
      )}
    </DashboardPage>
  )
}
