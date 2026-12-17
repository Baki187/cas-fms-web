import type { Weather } from '../../types/mission'
import { formatDateTime, formatKt } from '../../utils/format'

/** Hava durumu değerleri. testid öneki: "{prefix}-wind-speed" vb. */
export default function WeatherPanel({ weather, prefix }: { weather: Weather; prefix: string }) {
  const items = [
    { key: 'wind-speed', label: 'Rüzgâr', value: formatKt(weather.windSpeedKt) },
    { key: 'wind-direction', label: 'Yön', value: `${Math.round(weather.windDirectionDeg)}°` },
    { key: 'temperature', label: 'Sıcaklık', value: `${weather.temperatureC.toFixed(1).replace('.', ',')} °C` },
    { key: 'pressure', label: 'Basınç', value: `${Math.round(weather.pressureHpa)} hPa` },
  ]
  return (
    <div data-testid={`${prefix}-weather`}>
      <dl className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        {items.map((item) => (
          <div key={item.key} className="border border-line bg-bg px-3 py-2">
            <dt className="text-xs uppercase tracking-wider text-muted">{item.label}</dt>
            <dd data-testid={`${prefix}-${item.key}`} className="font-mono text-lg text-fg">
              {item.value}
            </dd>
          </div>
        ))}
      </dl>
      <p className="mt-1 font-mono text-[11px] text-muted">Alınma: {formatDateTime(weather.fetchedAt)}</p>
    </div>
  )
}
