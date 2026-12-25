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
    checking: { text: 'Sunucu kontrol ediliyor', color: 'text-muted', dot: 'bg-muted' },
    online: { text: 'Sunucu çevrimiçi', color: 'text-ok', dot: 'bg-ok' },
    offline: { text: 'Sunucu çevrimdışı', color: 'text-danger', dot: 'bg-danger' },
  }[status]

  return (
    <div
      data-testid="server-status"
      data-status={status}
      className={`flex items-center gap-2 text-small font-medium ${view.color}`}
    >
      <span className={`inline-block size-2 rounded-full ${view.dot}`} />
      {view.text}
    </div>
  )
}
