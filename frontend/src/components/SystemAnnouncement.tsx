import { useEffect, useState } from 'react'
import { getAnnouncement } from '../api/system'

const POLL_INTERVAL_MS = 60_000
const REFRESH_EVENT = 'announcement-changed'

/** Duyuru ayarı değişince çağrılır: bant 60 sn beklemeden yenilenir. */
export function refreshAnnouncement() {
  window.dispatchEvent(new Event(REFRESH_EVENT))
}

/** Sistem duyurusu bandı (REQ-SYS-01): üst çubuğun altında, duyuru aktifse görünür. */
export default function SystemAnnouncement() {
  const [text, setText] = useState('')

  useEffect(() => {
    async function refresh() {
      try {
        setText((await getAnnouncement()).text)
      } catch {
        // bant eski hâlinde kalır; 401 ve 503'ü client zaten ele alır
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

  if (!text) return null
  return (
    <div
      data-testid="system-announcement"
      role="status"
      className="border-b border-warn bg-warn/10 px-6 py-2 text-center text-sm font-bold break-words text-warn"
    >
      {text}
    </div>
  )
}
