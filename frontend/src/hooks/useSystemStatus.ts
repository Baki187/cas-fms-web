import { useEffect, useState } from 'react'
import { getSystemStatus } from '../api/system'
import type { SystemStatus } from '../types/system'

const POLL_INTERVAL_MS = 60_000
const REFRESH_EVENT = 'system-status-changed'

export interface SystemStatusState {
  connection: 'checking' | 'online' | 'offline'
  /** Yalnızca connection "online" iken dolu. */
  status: SystemStatus | null
}

/** Bakım modu değişince çağrılır: göstergeler 60 sn beklemeden yenilenir. */
export function refreshSystemStatus() {
  window.dispatchEvent(new Event(REFRESH_EVENT))
}

/** Sistem durumu, 60 sn'de bir yenilenir. Menü ve üst çubuk aynı sonucu kullanır; AppLayout'ta bir kez çağrılır. */
export function useSystemStatus(): SystemStatusState {
  const [state, setState] = useState<SystemStatusState>({ connection: 'checking', status: null })

  useEffect(() => {
    async function refresh() {
      try {
        setState({ connection: 'online', status: await getSystemStatus() })
      } catch {
        // 401 ve 503'ü client zaten ele alır
        setState({ connection: 'offline', status: null })
      }
    }
    void refresh()
    const timer = window.setInterval(() => void refresh(), POLL_INTERVAL_MS)
    window.addEventListener(REFRESH_EVENT, refresh)
    return () => {
      window.clearInterval(timer)
      window.removeEventListener(REFRESH_EVENT, refresh)
    }
  }, [])

  return state
}
