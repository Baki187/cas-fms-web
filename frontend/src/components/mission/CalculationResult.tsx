import type { Calculation } from '../../types/mission'
import { formatDateTime, formatDrag, formatKt, formatLb, formatLbPerHr, formatNm } from '../../utils/format'
import Panel from './Panel'
import RatioBar from './RatioBar'
import WeatherPanel from './WeatherPanel'

/** Hesap sonucu paneli: karar rozeti, gerekçeler, değer ızgarası, yakıt çubuğu, hava durumu ve uyarılar. */
export default function CalculationResult({ calc, internalFuelLb }: { calc: Calculation; internalFuelLb: number | null }) {
  const reasons = calc.reasons.map((r) => r.message)
  if (calc.routeFailure.code !== 'NONE' && !reasons.includes(calc.routeFailure.message)) {
    reasons.push(calc.routeFailure.message)
  }

  const values: { testId: string; label: string; value: string }[] = [
    { testId: 'calc-gross-weight', label: 'Brüt ağırlık', value: formatLb(calc.grossWeightLb) },
    { testId: 'calc-drag-index', label: 'Drag index', value: formatDrag(calc.totalDragIndex) },
    { testId: 'calc-fuel-flow', label: 'Yakıt akışı', value: formatLbPerHr(calc.fuelFlowLbPerHr) },
    { testId: 'calc-ground-speed', label: 'Yer hızı', value: formatKt(calc.groundSpeedKt) },
    { testId: 'calc-route-length', label: 'Rota uzunluğu', value: formatNm(calc.routeLengthNm) },
    { testId: 'calc-trip-fuel', label: 'Sefer yakıtı', value: formatLb(calc.tripFuelLb) },
    { testId: 'calc-reserve-fuel', label: 'Rezerv yakıt', value: formatLb(calc.reserveFuelLb) },
    { testId: 'calc-required-fuel', label: 'Gerekli yakıt', value: formatLb(calc.requiredFuelLb) },
    { testId: 'calc-bingo-fuel', label: 'Bingo', value: formatLb(calc.bingoFuelLb) },
    { testId: 'calc-joker-fuel', label: 'Joker', value: formatLb(calc.jokerFuelLb) },
  ]

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-6 border border-line bg-panel p-4">
        <div
          data-testid="calc-result"
          data-feasible={calc.feasible ? 'true' : 'false'}
          className={`border-2 px-6 py-3 font-mono text-2xl font-bold tracking-widest ${
            calc.feasible ? 'border-accent bg-accent/10 text-accent' : 'border-danger bg-danger/10 text-danger'
          }`}
        >
          {calc.feasible ? 'UYGUN' : 'UYGUN DEĞİL'}
        </div>
        <div className="min-w-0 flex-1">
          <ul data-testid="calc-reasons" className="space-y-1 text-sm">
            {reasons.length === 0 && <li className="text-muted">Tüm kontroller geçti.</li>}
            {reasons.map((reason) => (
              <li key={reason} className="border-l-2 border-danger pl-2 text-danger">
                {reason}
              </li>
            ))}
          </ul>
          <p className="mt-2 font-mono text-[11px] text-muted">Hesap zamanı: {formatDateTime(calc.calculatedAt)}</p>
        </div>
      </div>

      <dl className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
        {values.map((v) => (
          <div key={v.testId} className="border border-line bg-panel px-3 py-2">
            <dt className="text-xs uppercase tracking-wider text-muted">{v.label}</dt>
            <dd data-testid={v.testId} className="font-mono text-lg font-bold text-fg">
              {v.value}
            </dd>
          </div>
        ))}
      </dl>

      <div className="border border-line bg-panel p-4">
        <RatioBar
          testId="calc-fuel-bar"
          label="Gerekli yakıt / iç yakıt kapasitesi"
          value={calc.requiredFuelLb}
          max={internalFuelLb}
          caption={`${formatLb(calc.requiredFuelLb)} / ${formatLb(internalFuelLb)}`}
        />
      </div>

      <Panel title="Hava Durumu">
        <WeatherPanel weather={calc.weather} prefix="calc" />
        <ul data-testid="calc-warnings" className="mt-3 space-y-1 text-sm">
          {calc.warnings.map((w) => (
            <li key={w} className="border border-warn/60 bg-warn/10 px-3 py-2 text-warn">
              {w}
            </li>
          ))}
        </ul>
      </Panel>
    </div>
  )
}
