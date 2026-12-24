import { useMemo } from 'react'
import { AUDIT_ACTION_LABELS, auditTargetLabel, auditValueLabel } from '../types/admin'
import type { AuditLog } from '../types/admin'
import { formatDateTime } from '../utils/format'
import DataTable from './DataTable'
import type { Column } from './DataTable'

function columns(resource: string): Column<AuditLog>[] {
  return [
    { header: 'Zaman', render: (l) => formatDateTime(l.createdAt), className: 'font-mono whitespace-nowrap' },
    { header: 'İşlemi yapan', render: (l) => `${l.actorFullName} (${l.actorServiceNumber})` },
    { header: 'İşlem', render: (l) => AUDIT_ACTION_LABELS[l.action] ?? l.action },
    { header: 'Hedef', render: auditTargetLabel },
    {
      header: 'Eski → Yeni',
      render: (l) => (
        <span data-testid={`${resource}-change-${l.id}`}>
          {auditValueLabel(l, l.oldValue)} <span className="text-accent">→</span> {auditValueLabel(l, l.newValue)}
        </span>
      ),
    },
  ]
}

interface AuditLogTableProps {
  /** data-testid öneki (bkz. DataTable). */
  resource: string
  rows: AuditLog[] | null
  loading?: boolean
  onRowClick?: () => void
}

/** Denetim kayıtları tablosu (Denetim Kayıtları sayfası ve panolar). */
export default function AuditLogTable({ resource, rows, loading, onRowClick }: AuditLogTableProps) {
  const cols = useMemo(() => columns(resource), [resource])
  return (
    <DataTable
      resource={resource}
      columns={cols}
      rows={rows}
      loading={loading}
      emptyMessage="Henüz denetim kaydı yok"
      onRowClick={onRowClick}
    />
  )
}
