import { auditLogsApi } from '../../api/admin'
import DataTable from '../../components/DataTable'
import type { Column } from '../../components/DataTable'
import Page from '../../components/Page'
import { useApiData } from '../../hooks/useApiData'
import { AUDIT_ACTION_LABELS, AUDIT_VALUE_LABELS } from '../../types/admin'
import type { AuditLog } from '../../types/admin'
import { formatDateTime } from '../../utils/format'

function valueLabel(value: string | null): string {
  if (value == null) return '—'
  return AUDIT_VALUE_LABELS[value] ?? value
}

const COLUMNS: Column<AuditLog>[] = [
  { header: 'Zaman', render: (l) => formatDateTime(l.createdAt), className: 'font-mono whitespace-nowrap' },
  { header: 'İşlemi yapan', render: (l) => `${l.actorFullName} (${l.actorServiceNumber})` },
  { header: 'İşlem', render: (l) => AUDIT_ACTION_LABELS[l.action] ?? l.action },
  {
    header: 'Hedef kullanıcı',
    render: (l) => (l.targetServiceNumber ? `${l.targetFullName} (${l.targetServiceNumber})` : '—'),
  },
  {
    header: 'Eski → Yeni',
    render: (l) => (
      <span data-testid={`audit-log-change-${l.id}`}>
        {valueLabel(l.oldValue)} <span className="text-accent">→</span> {valueLabel(l.newValue)}
      </span>
    ),
  },
]

/** /admin/audit-logs — Denetim Kayıtları (yalnızca okuma, en yeni üstte). */
export default function AuditLogsPage() {
  const { data, loading, error } = useApiData(auditLogsApi.list)

  return (
    <Page title="Denetim Kayıtları" error={error}>
      <DataTable
        resource="audit-log"
        columns={COLUMNS}
        rows={data}
        loading={loading}
        emptyMessage="Henüz denetim kaydı yok"
      />
    </Page>
  )
}
