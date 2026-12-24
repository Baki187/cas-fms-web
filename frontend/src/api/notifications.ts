import type { Notification, NotificationPage } from '../types/notification'
import { api } from './client'

const PAGE_SIZE = 20
const CHANGED_EVENT = 'notifications-changed'

export const notificationsApi = {
  /** read verilmezse okunmuş ve okunmamışların hepsi (REQ-NOTIF-02). */
  list: (page = 0, read?: boolean) =>
    api.get<NotificationPage>(
      `/api/notifications?page=${page}&size=${PAGE_SIZE}${read === undefined ? '' : `&read=${read}`}`,
    ),
  unreadCount: () => api.get<{ count: number }>('/api/notifications/unread-count'),
  markRead: async (id: number) => {
    const result = await api.patch<Notification>(`/api/notifications/${id}/read`)
    window.dispatchEvent(new Event(CHANGED_EVENT))
    return result
  },
  markAllRead: async () => {
    const result = await api.patch<{ count: number }>('/api/notifications/read-all')
    window.dispatchEvent(new Event(CHANGED_EVENT))
    return result
  },
}

/** Okundu bilgisi değişince çağrılır: zil ve Bildirimler sayfası birbirini günceller. Aboneliği kaldıran işlevi döner. */
export function onNotificationsChanged(handler: () => void): () => void {
  window.addEventListener(CHANGED_EVENT, handler)
  return () => window.removeEventListener(CHANGED_EVENT, handler)
}
