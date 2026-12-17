import type { Notification } from '../types/notification'
import { api } from './client'

export const notificationsApi = {
  list: () => api.get<Notification[]>('/api/notifications'),
  unreadCount: () => api.get<{ count: number }>('/api/notifications/unread-count'),
  markRead: (id: number) => api.patch<Notification>(`/api/notifications/${id}/read`),
  markAllRead: () => api.patch<{ count: number }>('/api/notifications/read-all'),
}
