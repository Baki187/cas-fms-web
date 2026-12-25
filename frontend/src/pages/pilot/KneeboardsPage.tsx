import { Download } from 'lucide-react'
import { pilotApi } from '../../api/missions'
import DataTable from '../../components/DataTable'
import type { Column } from '../../components/DataTable'
import Page from '../../components/Page'
import { buttonClass } from '../../components/ui/styles'
import { useApiData } from '../../hooks/useApiData'
import type { Kneeboard } from '../../types/mission'
import { formatDateTime, formatInteger } from '../../utils/format'

/** Tablo satırı: kimlik, görevin kimliğidir. */
type KneeboardRow = Kneeboard & { id: number }

const COLUMNS: Column<KneeboardRow>[] = [
  { header: 'Görev adı', render: (k) => k.missionName, className: 'font-semibold' },
  {
    header: 'Uçak',
    render: (k) => (
      <span>
        <span className="num font-semibold">{k.aircraftTailNumber ?? '—'}</span>
        {k.aircraftTypeName && <span className="ml-2 text-muted">{k.aircraftTypeName}</span>}
      </span>
    ),
  },
  { header: 'Onay zamanı', render: (k) => formatDateTime(k.approvedAt), className: 'num whitespace-nowrap' },
  { header: 'BINGO (lb)', render: (k) => formatInteger(k.bingoFuelLb), numeric: true },
  { header: 'JOKER (lb)', render: (k) => formatInteger(k.jokerFuelLb), numeric: true },
]

const loadRows = async (): Promise<KneeboardRow[]> => (await pilotApi.kneeboards()).map((k) => ({ ...k, id: k.missionId }))

/** /pilot/kneeboards — pilotun onayladığı görevlerin uçuş kartları (REQ-KNEE-02). */
export default function KneeboardsPage() {
  const { data, loading, error } = useApiData(loadRows)

  return (
    <Page title="Uçuş kartlarım" section="Arşiv" error={error}>
      <DataTable
        resource="kneeboard"
        columns={COLUMNS}
        rows={data}
        loading={loading}
        emptyMessage="Henüz onaylanmış göreviniz yok."
        actions={(k) => (
          <a
            href={pilotApi.kneeboardUrl(k.id)}
            download={`ucus-karti-${k.id}.pdf`}
            data-testid={`kneeboard-download-${k.id}`}
            aria-label={`PDF indir: ${k.missionName}`}
            className={`${buttonClass()} hover:border-action hover:text-action`}
          >
            <Download aria-hidden size={17} />
            PDF indir
          </a>
        )}
      />
    </Page>
  )
}
