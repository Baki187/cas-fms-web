import { Link, useNavigate } from 'react-router-dom'
import type { AuditLog } from '../../types/admin'
import AuditLogTable from '../AuditLogTable'
import Panel from '../mission/Panel'

const AUDIT_LOGS = '/admin/audit-logs'

/** Son 10 denetim kaydı; satırlar Denetim Kayıtları sayfasını açar. */
export default function RecentAuditLogs({ logs }: { logs: AuditLog[] }) {
  const navigate = useNavigate()
  return (
    <Panel title="Son Denetim Kayıtları">
      <AuditLogTable resource="dash-audit-log" rows={logs} onRowClick={() => navigate(AUDIT_LOGS)} />
      <Link to={AUDIT_LOGS} data-testid="dash-audit-log-all" className="mt-3 inline-block font-mono text-xs text-accent hover:underline">
        Tümünü gör
      </Link>
    </Panel>
  )
}
