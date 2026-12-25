import { useCallback, useEffect, useState } from 'react'
import { notificationsApi, onNotificationsChanged } from '../api/notifications'
import NotificationRow from '../components/NotificationRow'
import Page, { PageActions } from '../components/Page'
import Button from '../components/ui/Button'
import EmptyState from '../components/ui/EmptyState'
import { selectClass } from '../components/ui/styles'
import { useToast } from '../context/ToastContext'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import { useOpenNotification } from '../hooks/useOpenNotification'

type Filter = 'all' | 'unread' | 'read'

/** Filtrenin API'deki `read` parametresi. */
const READ_PARAM: Record<Filter, boolean | undefined> = { all: undefined, unread: false, read: true }

/** /notifications — Bildirimler (tüm roller, REQ-NOTIF-02). */
export default function NotificationsPage() {
  const showToast = useToast()
  const actionErrors = useFormErrors()
  const [filter, setFilter] = useState<Filter>('all')
  const [page, setPage] = useState(0)
  const openNotification = useOpenNotification(actionErrors.setFromError)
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
      <PageActions>
        <Button size="lg" data-testid="notifications-read-all" onClick={markAllRead}>
          Tümünü okundu yap
        </Button>
      </PageActions>

      <div className="mb-3 flex items-center justify-between gap-4">
        <label className="flex items-center gap-3 text-muted">
          Göster
          <select
            data-testid="notifications-filter"
            value={filter}
            onChange={(e) => {
              setFilter(e.target.value as Filter)
              setPage(0)
            }}
            className={`${selectClass} w-40`}
          >
            <option value="all">Tümü</option>
            <option value="unread">Okunmamış</option>
            <option value="read">Okunmuş</option>
          </select>
        </label>
        {data && (
          <span data-testid="notifications-total" className="num text-muted">
            Toplam {data.totalElements}
          </span>
        )}
      </div>

      <ul data-testid="notifications-page-list" className="rounded-panel border border-line bg-panel">
        {loading && !data && <li className="px-4 py-6 text-muted">Yükleniyor…</li>}
        {data?.items.length === 0 && (
          <li>
            <EmptyState testId="notifications-empty">Bildirim yok</EmptyState>
          </li>
        )}
        {data?.items.map((item) => (
          <NotificationRow
            key={item.id}
            item={item}
            testId={`notifications-item-${item.id}`}
            onClick={() => void openNotification(item)}
          />
        ))}
      </ul>

      {data && (
        <div className="mt-3 flex items-center justify-end gap-3">
          <Button data-testid="notifications-prev" disabled={loading || page === 0} onClick={() => setPage(page - 1)}>
            Önceki
          </Button>
          <span data-testid="notifications-page-info" className="num text-muted">
            {data.page + 1} / {Math.max(1, data.totalPages)}
          </span>
          <Button data-testid="notifications-next" disabled={loading || page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>
            Sonraki
          </Button>
        </div>
      )}
    </Page>
  )
}
