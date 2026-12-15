import { useEffect, useState } from 'react'
import { getHealth } from '../api/health'

type Status = 'checking' | 'online' | 'offline'

/** /api/health çağrısına göre sunucu durumunu gösterir. */
export default function ServerStatus() {
  const [status, setStatus] = useState<Status>('checking')

  useEffect(() => {
    getHealth()
      .then((health) => setStatus(health.status === 'UP' ? 'online' : 'offline'))
      .catch(() => setStatus('offline'))
  }, [])

  const view = {
    checking: { text: 'Sunucu: KONTROL EDİLİYOR', color: 'text-muted', dot: 'bg-muted' },
    online: { text: 'Sunucu: ÇEVRİMİÇİ', color: 'text-accent', dot: 'bg-accent' },
    offline: { text: 'Sunucu: ÇEVRİMDIŞI', color: 'text-danger', dot: 'bg-danger' },
  }[status]

  return (
    <div
      data-testid="server-status"
      data-status={status}
      className={`flex items-center gap-2 font-mono text-xs tracking-wider ${view.color}`}
    >
      <span className={`inline-block h-2 w-2 ${view.dot}`} />
      {view.text}
    </div>
  )
}
