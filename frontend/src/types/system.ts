export type SettingKey = 'announcement_text' | 'announcement_active' | 'maintenance_mode'

export interface SystemSetting {
  key: SettingKey
  value: string
  /** Son değiştirenin adı; hiç değiştirilmediyse null. */
  updatedBy: string | null
  updatedAt: string
}

export const SETTING_LABELS: Record<SettingKey, string> = {
  announcement_text: 'Duyuru metni',
  announcement_active: 'Duyuru aktif',
  maintenance_mode: 'Bakım modu',
}

/** Sunucudaki sınırla aynıdır (SystemSettingService). */
export const MAX_ANNOUNCEMENT_LENGTH = 200
