import type { Weather } from '../../types/mission'
import { formatDateTime, formatKt, formatOneDecimal } from '../../utils/format'
import Readout from '../ui/Readout'

/** Hava durumu değerleri. testid öneki: "{prefix}-wind-speed" vb. */
export default function WeatherPanel({ weather, prefix }: { weather: Weather; prefix: string }) {
  return (
    <div data-testid={`${prefix}-weather`}>
      <dl className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        <Readout label="Rüzgâr" testId={`${prefix}-wind-speed`} value={formatKt(weather.windSpeedKt)} />
        <Readout label="Yön" testId={`${prefix}-wind-direction`} value={`${Math.round(weather.windDirectionDeg)}°`} />
        <Readout label="Sıcaklık" testId={`${prefix}-temperature`} value={`${formatOneDecimal(weather.temperatureC)} °C`} />
        <Readout label="Basınç" testId={`${prefix}-pressure`} value={`${Math.round(weather.pressureHpa)} hPa`} />
      </dl>
      <p className="num mt-2 text-small text-muted">Alınma: {formatDateTime(weather.fetchedAt)}</p>
    </div>
  )
}
