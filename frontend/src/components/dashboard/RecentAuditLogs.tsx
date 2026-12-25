import { Link, useNavigate } from 'react-router-dom'
import type { AuditLog } from '../../types/admin'
import AuditLogTable from '../AuditLogTable'
import Panel from '../ui/Panel'
import { linkClass } from '../ui/styles'

const AUDIT_LOGS = '/admin/audit-logs'

/** Son 10 denetim kaydı; satırlar Denetim Kayıtları sayfasını açar. */
export default function RecentAuditLogs({ logs }: { logs: AuditLog[] }) {
  const navigate = useNavigate()
  return (
    <Panel
      title="Son denetim kayıtları"
      flush
      className="min-w-0"
      actions={
        <Link to={AUDIT_LOGS} data-testid="dash-audit-log-all" className={`font-medium ${linkClass}`}>
          Tümünü gör
        </Link>
      }
    >
      <AuditLogTable resource="dash-audit-log" rows={logs} onRowClick={() => navigate(AUDIT_LOGS)} framed={false} />
    </Panel>
  )
}
