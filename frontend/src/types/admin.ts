import { ROLE_LABELS } from './auth'
import type { Role } from './auth'
import { SETTING_LABELS } from './system'
import type { SettingKey } from './system'

/** Backend DTO'larının TypeScript karşılıkları (bkz. /v3/api-docs). */

export interface AdminUser {
  id: number
  serviceNumber: string
  fullName: string
  rank: string
  role: Role
  active: boolean
}

export interface AuditLog {
  id: number
  action: string
  actorServiceNumber: string
  actorFullName: string
  targetUserId: number | null
  targetServiceNumber: string | null
  targetFullName: string | null
  /** Yalnızca SETTING_CHANGED kaydında dolu. */
  settingKey: SettingKey | null
  oldValue: string | null
  newValue: string | null
  createdAt: string
}

export type MunitionCategory = 'BOMB' | 'POD' | 'COUNTERMEASURE' | 'OTHER'

export interface Munition {
  id: number
  name: string
  category: MunitionCategory
  weightLb: number
  dragIndex: number
  modelFile: string | null
}

export type AircraftCategory = 'MULTIROLE' | 'ATTACK' | 'INTERCEPTOR'

export interface AircraftType {
  id: number
  name: string
  category: AircraftCategory
  emptyWeightLb: number
  mtowLb: number
  internalFuelLb: number
  baseFuelFlowLbPerHr: number
  cruiseSpeedKt: number
  modelFile: string | null
}

export interface Hardpoint {
  id: number
  aircraftTypeId: number
  stationNo: number
  maxLoadLb: number
  posX: number
  posY: number
  posZ: number
}

export interface AirBase {
  id: number
  name: string
  icaoCode: string
  latitude: number
  longitude: number
}

export interface Squadron {
  id: number
  name: string
  airBaseId: number
  airBaseName: string
}

export interface Aircraft {
  id: number
  tailNumber: string
  aircraftTypeId: number
  aircraftTypeName: string
  squadronId: number
  squadronName: string
  airBaseId: number
  airBaseName: string
}

export interface ThreatType {
  id: number
  name: string
  engagementRadiusNm: number
}

/** Arayüzde gösterilen Türkçe etiketler. */
export const MUNITION_CATEGORY_LABELS: Record<MunitionCategory, string> = {
  BOMB: 'Harici Yük',
  POD: 'Pod',
  COUNTERMEASURE: 'Koruma',
  OTHER: 'Diğer',
}

export const AIRCRAFT_CATEGORY_LABELS: Record<AircraftCategory, string> = {
  MULTIROLE: 'Çok Rollü',
  ATTACK: 'Taarruz',
  INTERCEPTOR: 'Önleme',
}

export const AUDIT_ACTION_LABELS: Record<string, string> = {
  ROLE_CHANGED: 'Rol değişti',
  USER_SUSPENDED: 'Hesap askıya alındı',
  USER_ACTIVATED: 'Hesap etkinleştirildi',
  PASSWORD_CHANGED: 'Parola değişti',
  SETTING_CHANGED: 'Ayar değişti',
}

/** Denetim kaydındaki eski/yeni değerler (rol adı veya hesap durumu). */
export const AUDIT_VALUE_LABELS: Record<string, string> = {
  ...ROLE_LABELS,
  ACTIVE: 'Aktif',
  SUSPENDED: 'Askıda',
}

/** Denetim kaydının eski/yeni değeri: rol ve durum adları, ayarlarda Açık / Kapalı ya da duyuru metni. */
export function auditValueLabel(log: AuditLog, value: string | null): string {
  if (value == null) return '—'
  if (log.settingKey === 'announcement_text') return value === '' ? '(boş)' : `"${value}"`
  if (log.settingKey) return value === 'true' ? 'Açık' : 'Kapalı'
  return AUDIT_VALUE_LABELS[value] ?? value
}

/** Denetim kaydının hedefi: kullanıcı veya ayar. */
export function auditTargetLabel(log: AuditLog): string {
  if (log.settingKey) return SETTING_LABELS[log.settingKey] ?? log.settingKey
  return log.targetServiceNumber ? `${log.targetFullName} (${log.targetServiceNumber})` : '—'
}
