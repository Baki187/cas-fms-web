import { auditLogsApi } from '../../api/admin'
import AuditLogTable from '../../components/AuditLogTable'
import Page from '../../components/Page'
import { useApiData } from '../../hooks/useApiData'

/** /admin/audit-logs — Denetim Kayıtları (yalnızca okuma, en yeni üstte). */
export default function AuditLogsPage() {
  const { data, loading, error } = useApiData(auditLogsApi.list)

  return (
    <Page title="Denetim kayıtları" section="Kayıtlar" error={error}>
      <AuditLogTable resource="audit-log" rows={data} loading={loading} />
    </Page>
  )
}
