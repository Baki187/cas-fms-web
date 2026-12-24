/** Bildirim (tüm roller). */
export interface Notification {
  id: number
  missionId: number | null
  message: string
  read: boolean
  createdAt: string
}

/** Sayfalı yanıt; page 0'dan başlar. */
export interface NotificationPage {
  items: Notification[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
