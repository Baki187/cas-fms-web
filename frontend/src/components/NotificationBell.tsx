import { useCallback, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bell } from 'lucide-react'
import { errorMessage } from '../api/client'
import { notificationsApi, onNotificationsChanged } from '../api/notifications'
import { useOpenNotification } from '../hooks/useOpenNotification'
import type { Notification } from '../types/notification'
import NotificationRow from './NotificationRow'
import { linkClass } from './ui/styles'

const POLL_INTERVAL_MS = 30_000

/** Üst çubuktaki bildirim zili: okunmamış sayı (30 sn'de bir yenilenir) + en yeni bildirimlerin açılır listesi. */
export default function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<Notification[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const containerRef = useRef<HTMLDivElement>(null)
  const openNotification = useOpenNotification((e) => setError(errorMessage(e)))

  const refreshCount = useCallback(async () => {
    try {
      setCount((await notificationsApi.unreadCount()).count)
    } catch {
      // sayaç sessizce eski değerinde kalır; 401 ise client zaten /login'e yönlendirir
    }
  }, [])

  const refreshList = useCallback(async () => {
    try {
      setItems((await notificationsApi.list()).items)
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

  // Okundu bilgisi burada veya Bildirimler sayfasında değişince sayaç ve açık liste yenilenir
  useEffect(
    () =>
      onNotificationsChanged(() => {
        void refreshCount()
        if (open) void refreshList()
      }),
    [open, refreshCount, refreshList],
  )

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

  async function markAllRead() {
    try {
      await notificationsApi.markAllRead()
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
        aria-label={`Bildirimler (${count} okunmamış)`}
        aria-expanded={open}
        className={`flex h-9 items-center gap-2 rounded-control border px-2.5 ${
          open ? 'border-action text-action' : 'border-transparent hover:bg-inset'
        }`}
      >
        <Bell aria-hidden size={19} />
        <span
          data-testid="notification-count"
          className={`num min-w-5 rounded-full px-1.5 text-center text-small font-semibold ${count > 0 ? 'bg-warn text-bg' : 'bg-inset text-muted'}`}
        >
          {count}
        </span>
      </button>

      {open && (
        <div
          data-testid="notification-list"
          className="absolute right-0 z-30 mt-2 w-96 animate-open rounded-control border border-control bg-panel"
        >
          <div className="flex items-center justify-between border-b border-line px-4 py-2">
            <span className="font-display text-sub font-semibold">Bildirimler</span>
            <button
              type="button"
              data-testid="notification-read-all"
              onClick={markAllRead}
              disabled={count === 0}
              className="font-medium text-action enabled:hover:underline disabled:cursor-not-allowed disabled:text-muted"
            >
              Tümünü okundu yap
            </button>
          </div>
          {error && (
            <p data-testid="notification-error" className="px-4 py-2 text-danger">
              {error}
            </p>
          )}
          <ul className="max-h-96 overflow-y-auto">
            {items === null && <li className="px-4 py-4 text-muted">Yükleniyor…</li>}
            {items?.length === 0 && (
              <li data-testid="notification-empty" className="px-4 py-4 text-muted">
                Bildirim yok
              </li>
            )}
            {items?.map((item) => (
              <NotificationRow
                key={item.id}
                item={item}
                testId={`notification-item-${item.id}`}
                onClick={() => {
                  if (item.missionId != null) setOpen(false)
                  void openNotification(item)
                }}
              />
            ))}
          </ul>
          <Link
            to="/notifications"
            data-testid="notification-see-all"
            onClick={() => setOpen(false)}
            className={`block border-t border-line px-4 py-2.5 text-center font-medium ${linkClass}`}
          >
            Tümünü gör
          </Link>
        </div>
      )}
    </div>
  )
}
