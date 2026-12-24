import { dashboardApi } from '../../api/dashboard'
import DashCard, { DashGrid } from '../../components/dashboard/DashCard'
import DashboardPage from '../../components/dashboard/DashboardPage'
import RecentAuditLogs from '../../components/dashboard/RecentAuditLogs'

/** /admin/dashboard — Yönetici panosu (REQ-DASH-01, REQ-DASH-02). */
export default function AdminDashboardPage() {
  return (
    <DashboardPage loader={dashboardApi.admin}>
      {(data) => (
        <>
          <DashGrid>
            <DashCard name="aircraft-type-count" label="Uçak tipi" value={data.aircraftTypeCount} to="/admin/aircraft-types" />
            <DashCard name="aircraft-count" label="Uçak" value={data.aircraftCount} to="/admin/fleet" />
            <DashCard name="munition-count" label="Harici yük" value={data.munitionCount} to="/admin/munitions" />
            <DashCard name="zone-type-count" label="Kısıtlı bölge tipi" value={data.zoneTypeCount} to="/admin/zone-types" />
            <DashCard
              name="stations-without-munition"
              label="Uyumlu yükü olmayan istasyon"
              value={data.stationsWithoutMunitionCount}
              tone={data.stationsWithoutMunitionCount > 0 ? 'warn' : 'ok'}
              to="/admin/aircraft-types"
            />
          </DashGrid>
          <RecentAuditLogs logs={data.recentAuditLogs} />
        </>
      )}
    </DashboardPage>
  )
}
