import type { ReactNode } from 'react'
import type { Calculation } from '../../types/mission'
import { formatDateTime, formatDrag, formatKt, formatLb, formatLbPerHr, formatNm } from '../../utils/format'
import Notice from '../ui/Notice'
import Panel from '../ui/Panel'
import Readout from '../ui/Readout'
import FuelStrip from './FuelStrip'
import Verdict from './Verdict'
import WeatherPanel from './WeatherPanel'

interface CalculationResultProps {
  calc: Calculation
  internalFuelLb: number | null
  /** Görev bu hesaptan sonra değişti mi? */
  stale: boolean
  /** Karar satırının sağındaki eylem (Hesapla). */
  action: ReactNode
  /** Hava durumunun yanındaki panel (hesap geçmişi). */
  aside: ReactNode
}

/** Hesap sonucu: karar → uyarılar → yakıt şeridi → yakıt / uçak ve rota değerleri → hava durumu. */
export default function CalculationResult({ calc, internalFuelLb, stale, action, aside }: CalculationResultProps) {
  const reasons = calc.reasons.map((r) => r.message)
  if (calc.routeFailure.code !== 'NONE' && !reasons.includes(calc.routeFailure.message)) {
    reasons.push(calc.routeFailure.message)
  }

  return (
    <>
      <div className="flex flex-wrap items-center gap-x-6 gap-y-3 rounded-panel border border-line bg-panel p-4">
        <Verdict testId="calc-result" feasible={calc.feasible} stale={stale} />
        <div className="min-w-0 flex-1">
          <ul data-testid="calc-reasons" className="space-y-1">
            {reasons.length === 0 && <li>Tüm kontroller geçti.</li>}
            {reasons.map((reason) => (
              <li key={reason} className={stale ? 'text-muted' : 'text-danger'}>
                {reason}
              </li>
            ))}
          </ul>
          <p className="num mt-1 text-small text-muted">Hesap zamanı: {formatDateTime(calc.calculatedAt)}</p>
        </div>
        {action}
      </div>

      {stale && (
        <Notice tone="warn" testId="calc-stale-warning" role="status">
          Görev bu hesaptan sonra değişti. Aşağıdaki sonuç eski; yeniden hesaplayın.
        </Notice>
      )}
      <ul data-testid="calc-warnings" className="space-y-2 empty:hidden">
        {calc.warnings.map((w) => (
          <Notice key={w} tone="warn" as="li">
            {w}
          </Notice>
        ))}
      </ul>

      <div className="rounded-panel border border-line bg-panel px-4 pt-3 pb-4">
        <FuelStrip
          testId="calc-fuel-bar"
          requiredLb={calc.requiredFuelLb}
          bingoLb={calc.bingoFuelLb}
          jokerLb={calc.jokerFuelLb}
          capacityLb={internalFuelLb}
          stale={stale}
        />
      </div>

      <div className="grid gap-4 xl:grid-cols-2">
        <Panel title="Yakıt">
          <dl className="grid grid-cols-6 gap-2">
            <Readout className="col-span-3" size="lg" label="BINGO" testId="calc-bingo-fuel" value={formatLb(calc.bingoFuelLb)} />
            <Readout className="col-span-3" size="lg" label="JOKER" testId="calc-joker-fuel" value={formatLb(calc.jokerFuelLb)} />
            <Readout className="col-span-2" label="Sefer yakıtı" testId="calc-trip-fuel" value={formatLb(calc.tripFuelLb)} />
            <Readout className="col-span-2" label="Rezerv yakıt" testId="calc-reserve-fuel" value={formatLb(calc.reserveFuelLb)} />
            <Readout className="col-span-2" label="Gerekli yakıt" testId="calc-required-fuel" value={formatLb(calc.requiredFuelLb)} />
          </dl>
        </Panel>
        <Panel title="Uçak ve rota">
          <dl className="grid grid-cols-6 gap-2">
            <Readout className="col-span-3" size="lg" label="Rota uzunluğu" testId="calc-route-length" value={formatNm(calc.routeLengthNm)} />
            <Readout className="col-span-3" size="lg" label="Yer hızı" testId="calc-ground-speed" value={formatKt(calc.groundSpeedKt)} />
            <Readout className="col-span-2" label="Brüt ağırlık" testId="calc-gross-weight" value={formatLb(calc.grossWeightLb)} />
            <Readout className="col-span-2" label="Drag index" testId="calc-drag-index" value={formatDrag(calc.totalDragIndex)} />
            <Readout className="col-span-2" label="Yakıt akışı" testId="calc-fuel-flow" value={formatLbPerHr(calc.fuelFlowLbPerHr)} />
          </dl>
        </Panel>
        <Panel title="Hava durumu">
          <WeatherPanel weather={calc.weather} prefix="calc" />
        </Panel>
        {aside}
      </div>
    </>
  )
}
