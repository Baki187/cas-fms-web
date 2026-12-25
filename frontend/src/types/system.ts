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

/** /api/system/status. defaultBaseWeather, hava durumu servisi kapalıysa null. */
export interface SystemStatus {
  server: 'UP' | 'DOWN'
  weatherService: 'UP' | 'DOWN'
  maintenanceMode: boolean
  defaultBaseWeather: { icao: string; windSpeedKt: number; windDirectionDeg: number; temperatureC: number } | null
}
