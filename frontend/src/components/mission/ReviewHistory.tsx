import DataTable from '../DataTable'
import type { Column } from '../DataTable'
import { REVIEW_DECISION_LABELS } from '../../types/mission'
import type { Review } from '../../types/mission'
import { formatDateTime } from '../../utils/format'

const COLUMNS: Column<Review>[] = [
  { header: 'Tarih', render: (r) => formatDateTime(r.createdAt), className: 'num whitespace-nowrap' },
  { header: 'Pilot', render: (r) => `${r.pilotRank} ${r.pilotName}` },
  {
    header: 'Karar',
    render: (r) => (
      <span className={`font-medium ${r.decision === 'APPROVE' ? 'text-ok' : 'text-warn'}`}>{REVIEW_DECISION_LABELS[r.decision]}</span>
    ),
  },
  { header: 'Not', render: (r) => r.note ?? '—', className: 'break-words' },
]

/** İnceleme geçmişi (yeniden eskiye), panel içinde. Tablo: review-table, satır: review-row-{id}. */
export default function ReviewHistory({ reviews, loading = false }: { reviews: Review[] | null; loading?: boolean }) {
  return (
    <DataTable resource="review" columns={COLUMNS} rows={reviews} loading={loading} emptyMessage="Henüz inceleme yok" framed={false} />
  )
}
