import type { PageResponse } from './page'

/** Bildirim (tüm roller). */
export interface Notification {
  id: number
  missionId: number | null
  message: string
  read: boolean
  createdAt: string
}

export type NotificationPage = PageResponse<Notification>
