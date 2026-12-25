import { useState } from 'react'
import DataTable from '../../../components/DataTable'
import type { Column } from '../../../components/DataTable'
import CalculationResult from '../../../components/mission/CalculationResult'
import Button from '../../../components/ui/Button'
import EmptyState from '../../../components/ui/EmptyState'
import Notice from '../../../components/ui/Notice'
import Panel from '../../../components/ui/Panel'
import type { Calculation, CalculationSummary } from '../../../types/mission'
import { formatDateTime, formatInteger, formatOneDecimal } from '../../../utils/format'

const HISTORY_COLUMNS: Column<CalculationSummary>[] = [
  { header: 'Zaman', render: (c) => formatDateTime(c.calculatedAt), className: 'num whitespace-nowrap' },
  {
    header: 'Karar',
    render: (c) => (
      <span className={`font-display font-semibold whitespace-nowrap ${c.feasible ? 'text-ok' : 'text-danger'}`}>
        {c.feasible ? 'UYGUN' : 'UYGUN DEĞİL'}
      </span>
    ),
  },
  { header: 'Rota (NM)', render: (c) => formatOneDecimal(c.routeLengthNm), numeric: true },
  { header: 'Gerekli (lb)', render: (c) => formatInteger(c.requiredFuelLb), numeric: true },
  { header: 'BINGO (lb)', render: (c) => formatInteger(c.bingoFuelLb), numeric: true },
]

interface CalcTabProps {
  latest: Calculation | null
  history: CalculationSummary[] | null
  internalFuelLb: number | null
  readOnly: boolean
  /** Kaydedilmemiş sekme var mı? Hesap kayıtlı veriyle yapılır. */
  hasUnsaved: boolean
  /** Görev son hesaptan sonra değişti mi? */
  stale: boolean
  onCalculate: () => Promise<void>
}

/** Hesap (REQ-CALC-11, REQ-CALC-12, REQ-WX-03). */
export default function CalcTab({ latest, history, internalFuelLb, readOnly, hasUnsaved, stale, onCalculate }: CalcTabProps) {
  const [running, setRunning] = useState(false)

  async function run() {
    setRunning(true)
    try {
      await onCalculate()
    } finally {
      setRunning(false)
    }
  }

  const runButton = (
    <Button variant="primary" size="lg" data-testid="calc-run-button" disabled={readOnly || running} onClick={run}>
      {running ? 'Hesaplanıyor…' : 'Hesapla'}
    </Button>
  )
  const historyPanel = (
    <Panel title="Hesap geçmişi" flush className="min-w-0">
      <DataTable
        resource="calc-history"
        columns={HISTORY_COLUMNS}
        rows={history}
        loading={history === null}
        emptyMessage="Hesap geçmişi yok"
        framed={false}
      />
    </Panel>
  )

  return (
    <div className="space-y-4">
      {hasUnsaved && !readOnly && (
        <Notice tone="warn" testId="calc-unsaved-warning">
          Kaydedilmemiş değişiklikler hesaba dahil edilmez.
        </Notice>
      )}
      {latest ? (
        <CalculationResult calc={latest} internalFuelLb={internalFuelLb} stale={stale} action={runButton} aside={historyPanel} />
      ) : (
        <>
          <div className="rounded-panel border border-line bg-panel pb-6 text-center">
            <EmptyState testId="calc-empty">Bu görev henüz hesaplanmadı.</EmptyState>
            {runButton}
          </div>
          {historyPanel}
        </>
      )}
    </div>
  )
}
