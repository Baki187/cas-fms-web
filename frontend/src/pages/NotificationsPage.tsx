import { useCallback, useEffect, useState } from 'react'
import { notificationsApi, onNotificationsChanged } from '../api/notifications'
import NotificationRow from '../components/NotificationRow'
import Page from '../components/Page'
import { btnSecondary, inputBase } from '../components/ui'
import { useToast } from '../context/ToastContext'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import type { Notification } from '../types/notification'

type Filter = 'all' | 'unread' | 'read'

/** Filtrenin API'deki `read` parametresi. */
const READ_PARAM: Record<Filter, boolean | undefined> = { all: undefined, unread: false, read: true }

/** /notifications — Bildirimler (tüm roller, REQ-NOTIF-02). */
export default function NotificationsPage() {
  const showToast = useToast()
  const actionErrors = useFormErrors()
  const [filter, setFilter] = useState<Filter>('all')
  const [page, setPage] = useState(0)
  const loader = useCallback(() => notificationsApi.list(page, READ_PARAM[filter]), [page, filter])
  const { data, loading, error, reload } = useApiData(loader)

  // Okundu bilgisi burada veya zilde değişince liste yenilenir
  useEffect(() => onNotificationsChanged(() => void reload()), [reload])

  // "Okunmamış" filtresinde kayıtlar okundukça son sayfa boşalabilir → var olan son sayfaya dön
  useEffect(() => {
    if (data && data.page === page && page > 0 && page >= data.totalPages) {
      setPage(Math.max(0, data.totalPages - 1))
    }
  }, [data, page])

  async function markRead(item: Notification) {
    if (item.read) return
    try {
      await notificationsApi.markRead(item.id)
      actionErrors.clear()
    } catch (e) {
      actionErrors.setFromError(e)
    }
  }

  async function markAllRead() {
    try {
      await notificationsApi.markAllRead()
      actionErrors.clear()
      showToast('Tüm bildirimler okundu yapıldı')
    } catch (e) {
      actionErrors.setFromError(e)
    }
  }

  return (
    <Page
      title="Bildirimler"
      error={actionErrors.message ?? error}
      onDismissError={actionErrors.message ? actionErrors.clear : undefined}
    >
      <div className="max-w-3xl">
        <div className="mb-3 flex items-center justify-between gap-4">
          <label className="flex items-center gap-3 text-xs uppercase tracking-wider text-muted">
            Göster
            <select
              data-testid="notifications-filter"
              value={filter}
              onChange={(e) => {
                setFilter(e.target.value as Filter)
                setPage(0)
              }}
              className={`${inputBase} border-line normal-case`}
            >
              <option value="all">Tümü</option>
              <option value="unread">Okunmamış</option>
              <option value="read">Okunmuş</option>
            </select>
          </label>
          <button type="button" data-testid="notifications-read-all" onClick={markAllRead} className={btnSecondary}>
            Tümünü okundu yap
          </button>
        </div>

        <ul data-testid="notifications-page-list" className="border border-line bg-panel">
          {loading && !data && <li className="px-4 py-6 font-mono text-xs text-muted">YÜKLENİYOR…</li>}
          {data?.items.length === 0 && (
            <li data-testid="notifications-empty" className="px-4 py-8 text-center text-sm text-muted">
              Bildirim yok
            </li>
          )}
          {data?.items.map((item) => (
            <NotificationRow
              key={item.id}
              item={item}
              testId={`notifications-item-${item.id}`}
              onClick={() => markRead(item)}
            />
          ))}
        </ul>

        {data && (
          <div className="mt-3 flex items-center justify-between gap-4">
            <span data-testid="notifications-total" className="font-mono text-xs text-muted">
              Toplam {data.totalElements}
            </span>
            <div className="flex items-center gap-3">
              <button
                type="button"
                data-testid="notifications-prev"
                disabled={loading || page === 0}
                onClick={() => setPage(page - 1)}
                className={btnSecondary}
              >
                Önceki
              </button>
              <span data-testid="notifications-page-info" className="font-mono text-xs text-muted">
                {data.page + 1} / {Math.max(1, data.totalPages)}
              </span>
              <button
                type="button"
                data-testid="notifications-next"
                disabled={loading || page + 1 >= data.totalPages}
                onClick={() => setPage(page + 1)}
                className={btnSecondary}
              >
                Sonraki
              </button>
            </div>
          </div>
        )}
      </div>
    </Page>
  )
}
