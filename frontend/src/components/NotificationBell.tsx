import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../api/client'
import { notificationsApi } from '../api/notifications'
import type { Notification } from '../types/notification'
import { formatDateTime } from '../utils/format'

const POLL_INTERVAL_MS = 30_000

/** Üst çubuktaki bildirim zili: okunmamış sayı (30 sn'de bir yenilenir) + açılır liste. */
export default function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<Notification[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const containerRef = useRef<HTMLDivElement>(null)

  const refreshCount = useCallback(async () => {
    try {
      setCount((await notificationsApi.unreadCount()).count)
    } catch {
      // sayaç sessizce eski değerinde kalır; 401 ise client zaten /login'e yönlendirir
    }
  }, [])

  const refreshList = useCallback(async () => {
    try {
      setItems(await notificationsApi.list())
      setError(null)
    } catch (e) {
      setError(errorMessage(e))
    }
  }, [])

  useEffect(() => {
    void refreshCount()
    const timer = window.setInterval(() => void refreshCount(), POLL_INTERVAL_MS)
    return () => window.clearInterval(timer)
  }, [refreshCount])

  // Liste açıkken dışarı tıklanınca kapanır
  useEffect(() => {
    if (!open) return
    function onClick(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [open])

  function toggle() {
    if (!open) {
      void refreshList()
      void refreshCount()
    }
    setOpen(!open)
  }

  async function markRead(item: Notification) {
    if (item.read) return
    try {
      await notificationsApi.markRead(item.id)
      await Promise.all([refreshList(), refreshCount()])
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  async function markAllRead() {
    try {
      const result = await notificationsApi.markAllRead()
      setCount(result.count)
      await refreshList()
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        data-testid="notification-bell"
        onClick={toggle}
        aria-label="Bildirimler"
        className={`flex items-center gap-2 border px-3 py-1.5 font-mono text-xs uppercase tracking-widest ${
          open ? 'border-accent text-accent' : 'border-line text-fg hover:border-fg'
        }`}
      >
        Bildirim
        <span
          data-testid="notification-count"
          className={`min-w-5 px-1 text-center font-bold ${count > 0 ? 'bg-warn text-bg' : 'bg-line text-muted'}`}
        >
          {count}
        </span>
      </button>

      {open && (
        <div
          data-testid="notification-list"
          className="absolute right-0 z-30 mt-2 w-96 border border-line bg-panel shadow-lg"
        >
          <div className="flex items-center justify-between border-b border-line px-4 py-2">
            <span className="font-mono text-xs uppercase tracking-widest text-muted">Bildirimler</span>
            <button
              type="button"
              data-testid="notification-read-all"
              onClick={markAllRead}
              disabled={count === 0}
              className="font-mono text-xs text-accent hover:underline disabled:cursor-not-allowed disabled:opacity-40 disabled:no-underline"
            >
              Tümünü okundu yap
            </button>
          </div>
          {error && (
            <p data-testid="notification-error" className="px-4 py-2 text-xs text-danger">
              {error}
            </p>
          )}
          <ul className="max-h-96 overflow-y-auto">
            {items === null && <li className="px-4 py-4 font-mono text-xs text-muted">YÜKLENİYOR…</li>}
            {items?.length === 0 && (
              <li data-testid="notification-empty" className="px-4 py-4 text-sm text-muted">
                Bildirim yok
              </li>
            )}
            {items?.map((item) => (
              <li key={item.id}>
                <button
                  type="button"
                  data-testid={`notification-item-${item.id}`}
                  data-read={item.read ? 'true' : 'false'}
                  onClick={() => markRead(item)}
                  className={`block w-full border-b border-line px-4 py-2 text-left last:border-b-0 hover:bg-bg ${
                    item.read ? 'text-muted' : 'border-l-2 border-l-warn text-fg'
                  }`}
                >
                  <span className="block text-sm">{item.message}</span>
                  <span className="font-mono text-[11px] text-muted">{formatDateTime(item.createdAt)}</span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
