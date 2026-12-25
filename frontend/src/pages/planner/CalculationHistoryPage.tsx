import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { plannerApi } from '../../api/missions'
import DataTable from '../../components/DataTable'
import type { Column } from '../../components/DataTable'
import Page from '../../components/Page'
import StatusBadge, { FeasibleBadge } from '../../components/StatusBadge'
import Field, { describedBy } from '../../components/ui/Field'
import Pager from '../../components/ui/Pager'
import { inputClass, selectClass } from '../../components/ui/styles'
import { useApiData } from '../../hooks/useApiData'
import type { CalculationFilter, CalculationHistoryItem } from '../../types/mission'
import { formatDateTime, formatInteger, formatOneDecimal } from '../../utils/format'

const COLUMNS: Column<CalculationHistoryItem>[] = [
  { header: 'Görev adı', render: (c) => c.missionName, className: 'font-semibold' },
  { header: 'Zaman', render: (c) => formatDateTime(c.calculatedAt), className: 'num whitespace-nowrap' },
  { header: 'Karar', render: (c) => <FeasibleBadge feasible={c.feasible} testId={`calc-history-result-${c.id}`} /> },
  { header: 'Gerekli yakıt (lb)', render: (c) => formatInteger(c.requiredFuelLb), numeric: true },
  { header: 'Rota uzunluğu (NM)', render: (c) => formatOneDecimal(c.routeLengthNm), numeric: true },
  {
    header: 'Hava durumu',
    render: (c) =>
      c.fallbackUsed ? (
        <StatusBadge label="Standart atmosfer" tone="warn" testId={`calc-history-fallback-${c.id}`} />
      ) : (
        <span className="text-muted">Servisten alındı</span>
      ),
  },
]

const NO_FILTER: CalculationFilter = { result: 'all', from: '', to: '' }

/** /planner/calculations — planlamacının tüm görevlerindeki hesaplar (REQ-CALC-14). */
export default function CalculationHistoryPage() {
  const navigate = useNavigate()
  const [filter, setFilter] = useState(NO_FILTER)
  const [page, setPage] = useState(0)
  // Sunucudaki kuralın aynısı; ters aralık için istek atılmaz
  const reversed = filter.from !== '' && filter.to !== '' && filter.to < filter.from
  const loader = useCallback(
    () => (reversed ? Promise.resolve(null) : plannerApi.allCalculations(page, filter)),
    [reversed, page, filter],
  )
  const { data, loading, error } = useApiData(loader)

  function change(patch: Partial<CalculationFilter>) {
    setFilter((prev) => ({ ...prev, ...patch }))
    setPage(0)
  }

  const filtered = filter.result !== 'all' || filter.from !== '' || filter.to !== ''
  const dateError = reversed ? 'Başlangıçtan önce olamaz' : undefined

  return (
    <Page title="Hesap geçmişi" section="Planlama araçları" error={error}>
      <div className="flex flex-wrap items-start gap-x-4">
        <Field id="calc-history-filter-result" label="Sonuç">
          <select
            id="calc-history-filter-result"
            data-testid="calc-history-filter-result"
            value={filter.result}
            onChange={(e) => change({ result: e.target.value as CalculationFilter['result'] })}
            className={`${selectClass} w-44`}
          >
            <option value="all">Tümü</option>
            <option value="feasible">UYGUN</option>
            <option value="infeasible">UYGUN DEĞİL</option>
          </select>
        </Field>
        <Field id="calc-history-filter-from" label="Başlangıç tarihi">
          <input
            id="calc-history-filter-from"
            data-testid="calc-history-filter-from"
            type="date"
            value={filter.from}
            onChange={(e) => change({ from: e.target.value })}
            className={`${inputClass} num w-44`}
          />
        </Field>
        <Field id="calc-history-filter-to" label="Bitiş tarihi" error={dateError}>
          <input
            id="calc-history-filter-to"
            data-testid="calc-history-filter-to"
            type="date"
            value={filter.to}
            onChange={(e) => change({ to: e.target.value })}
            className={`${inputClass} num w-44`}
            {...describedBy('calc-history-filter-to', dateError)}
          />
        </Field>
        {data && (
          <span data-testid="calc-history-total" className="num ml-auto self-center text-muted">
            Toplam {data.totalElements}
          </span>
        )}
      </div>

      <DataTable
        resource="calc-history"
        columns={COLUMNS}
        rows={data?.items ?? null}
        loading={loading}
        emptyMessage={filtered ? 'Filtreye uyan hesap yok.' : 'Henüz hesap yapılmadı.'}
        onRowClick={(c) => navigate(`/planner/missions/${c.missionId}?tab=calc`)}
      />
      {data && <Pager prefix="calc-history" page={page} totalPages={data.totalPages} loading={loading} onChange={setPage} />}
    </Page>
  )
}
