import { api } from './client'
import type { AdminUser } from '../types/admin'
import type { SettingKey, SystemSetting, SystemStatus } from '../types/system'

/** Yönetici hesapları. Rol ve durum değişikliği ortak /api/admin/users uçlarından yapılır. */
export const adminAccountsApi = {
  list: () => api.get<AdminUser[]>('/api/super-admin/admins'),
  create: (body: Record<string, unknown>) => api.post<AdminUser>('/api/super-admin/admins', body),
}

export const settingsApi = {
  list: () => api.get<SystemSetting[]>('/api/super-admin/settings'),
  update: (key: SettingKey, value: string) =>
    api.put<SystemSetting>(`/api/super-admin/settings/${key}`, { value }),
}

/** Aktif duyuru; duyuru yoksa metin boştur. */
export const getAnnouncement = () => api.get<{ text: string }>('/api/system/announcement')

export const getSystemStatus = () => api.get<SystemStatus>('/api/system/status')
