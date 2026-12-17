import { useState } from 'react'
import DataTable from '../../../components/DataTable'
import type { Column } from '../../../components/DataTable'
import CalculationResult from '../../../components/mission/CalculationResult'
import { btnPrimary } from '../../../components/ui'
import type { Calculation, CalculationSummary } from '../../../types/mission'
import { formatDateTime, formatLb, formatNm } from '../../../utils/format'

const HISTORY_COLUMNS: Column<CalculationSummary>[] = [
  { header: 'Zaman', render: (c) => formatDateTime(c.calculatedAt), className: 'font-mono whitespace-nowrap' },
  {
    header: 'Karar',
    render: (c) => (
      <span className={`font-mono text-xs font-bold ${c.feasible ? 'text-accent' : 'text-danger'}`}>
        {c.feasible ? 'UYGUN' : 'UYGUN DEĞİL'}
      </span>
    ),
  },
  { header: 'Rota', render: (c) => formatNm(c.routeLengthNm), numeric: true },
  { header: 'Gerekli yakıt', render: (c) => formatLb(c.requiredFuelLb), numeric: true },
  { header: 'Bingo', render: (c) => formatLb(c.bingoFuelLb), numeric: true },
]

interface CalcTabProps {
  latest: Calculation | null
  history: CalculationSummary[] | null
  internalFuelLb: number | null
  readOnly: boolean
  /** Kaydedilmemiş sekme var mı? Hesap kayıtlı veriyle yapılır. */
  hasUnsaved: boolean
  onCalculate: () => Promise<void>
}

/** Hesap (REQ-CALC-11, REQ-CALC-12, REQ-WX-03). */
export default function CalcTab({ latest, history, internalFuelLb, readOnly, hasUnsaved, onCalculate }: CalcTabProps) {
  const [running, setRunning] = useState(false)

  async function run() {
    setRunning(true)
    try {
      await onCalculate()
    } finally {
      setRunning(false)
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-4">
        <button
          type="button"
          data-testid="calc-run-button"
          disabled={readOnly || running}
          onClick={run}
          className={`${btnPrimary} px-6 py-2 text-sm`}
        >
          {running ? 'Hesaplanıyor…' : 'Hesapla'}
        </button>
        {hasUnsaved && !readOnly && (
          <span data-testid="calc-unsaved-warning" className="text-sm text-warn">
            Kaydedilmemiş değişiklikler hesaba dahil edilmez.
          </span>
        )}
      </div>

      {latest ? (
        <CalculationResult calc={latest} internalFuelLb={internalFuelLb} />
      ) : (
        <p data-testid="calc-empty" className="border border-line bg-panel px-4 py-6 text-center text-sm text-muted">
          Bu görev henüz hesaplanmadı.
        </p>
      )}

      <div>
        <h2 className="mb-2 font-mono text-xs font-bold uppercase tracking-widest text-muted">Hesap Geçmişi</h2>
        <DataTable
          resource="calc-history"
          columns={HISTORY_COLUMNS}
          rows={history}
          loading={history === null}
          emptyMessage="Hesap geçmişi yok"
        />
      </div>
    </div>
  )
}
