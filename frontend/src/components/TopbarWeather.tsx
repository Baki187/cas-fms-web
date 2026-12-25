import { CloudOff, Wind } from 'lucide-react'
import type { SystemStatusState } from '../hooks/useSystemStatus'
import { formatKt, formatOneDecimal } from '../utils/format'

/** Varsayılan üssün rüzgâr ve sıcaklık özeti; servis veya sunucu kapalıysa "Hava durumu yok". */
export default function TopbarWeather({ system }: { system: SystemStatusState }) {
  const weather = system.status?.defaultBaseWeather
  const Icon = weather ? Wind : CloudOff
  if (system.connection === 'checking') return null
  return (
    <div data-testid="topbar-weather" className="flex items-center gap-2 whitespace-nowrap text-muted">
      <Icon aria-hidden size={18} className="shrink-0" />
      {weather ? (
        <span className="num">
          <span className="font-semibold text-fg">{weather.icao}</span> Rüzgâr{' '}
          <span className="font-semibold text-fg">
            {Math.round(weather.windDirectionDeg)}° / {formatKt(weather.windSpeedKt)}
          </span>
          , <span className="font-semibold text-fg">{formatOneDecimal(weather.temperatureC)} °C</span>
        </span>
      ) : (
        'Hava durumu yok'
      )}
    </div>
  )
}
