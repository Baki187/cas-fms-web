import { useNavigate } from 'react-router-dom'
import { notificationsApi } from '../api/notifications'
import { useAuth } from '../context/AuthContext'
import type { Notification } from '../types/notification'
import { missionPath } from '../types/auth'

/**
 * Bildirime tıklama: okundu yapar ve ilgili görevi açar (görevi yoksa sayfada kalır).
 * Okundu isteği başarısız olsa da görev açılır; hata yalnızca sayfada kalınıyorsa çağırana bildirilir.
 */
export function useOpenNotification(onError: (error: unknown) => void) {
  const navigate = useNavigate()
  const { user } = useAuth()

  return async (item: Notification) => {
    const path = user && item.missionId != null ? missionPath(user.role, item.missionId) : null
    const marked = item.read ? Promise.resolve() : notificationsApi.markRead(item.id)
    if (path) navigate(path)
    try {
      await marked
    } catch (e) {
      if (!path) onError(e)
    }
  }
}
