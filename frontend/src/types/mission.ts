import type { BadgeTone } from '../components/StatusBadge'
import type { AircraftType, Hardpoint, Munition } from './admin'

/** Görev, hesap ve inceleme DTO'larının TypeScript karşılıkları (bkz. /v3/api-docs). */

export type MissionStatus = 'DRAFT' | 'PENDING_REVIEW' | 'APPROVED' | 'REVISION_REQUESTED'
export type WaypointType = 'BASE' | 'IP' | 'TARGET'
export type ReviewDecision = 'APPROVE' | 'REVISION'

export interface MissionSummary {
  id: number
  name: string
  status: MissionStatus
  aircraftTailNumber: string | null
  pilotName: string | null
  loiterMinutes: number
  createdAt: string
  updatedAt: string
}

export interface LoadoutItem {
  hardpointId: number
  stationNo: number
  maxLoadLb: number
  munitionId: number
  munitionName: string
  weightLb: number
  dragIndex: number
}

export interface WaypointItem {
  sequenceNo: number
  type: WaypointType
  latitude: number
  longitude: number
}

export interface ThreatSiteItem {
  id: number
  threatTypeId: number
  threatTypeName: string
  engagementRadiusNm: number
  latitude: number
  longitude: number
}

export interface MissionDetail {
  id: number
  name: string
  status: MissionStatus
  loiterMinutes: number
  plannerName: string
  aircraft: { id: number; tailNumber: string; aircraftTypeId: number; aircraftTypeName: string } | null
  pilot: { id: number; rank: string; fullName: string } | null
  loadouts: LoadoutItem[]
  waypoints: WaypointItem[]
  threatSites: ThreatSiteItem[]
  createdAt: string
  updatedAt: string
}

export interface Coded {
  code: string
  message: string
}

export interface Weather {
  windSpeedKt: number
  windDirectionDeg: number
  temperatureC: number
  pressureHpa: number
  fetchedAt: string
}

export interface GeoPoint {
  lat: number
  lon: number
}

/** Hesaplanan rotanın bir bacağı (REQ-ROUTE-04); rota bulunamadıysa path düz çizgidir. */
export interface RouteLeg {
  from: GeoPoint
  to: GeoPoint
  lengthNm: number
  path: GeoPoint[]
}

export interface Calculation {
  id: number
  calculatedAt: string
  totalDragIndex: number
  grossWeightLb: number
  fuelFlowLbPerHr: number
  groundSpeedKt: number | null
  routeLengthNm: number | null
  tripFuelLb: number | null
  reserveFuelLb: number | null
  requiredFuelLb: number | null
  bingoFuelLb: number | null
  jokerFuelLb: number | null
  feasible: boolean
  reasons: Coded[]
  routeFailure: Coded
  route: RouteLeg[]
  weather: Weather
  fallbackUsed: boolean
  warnings: string[]
}

export interface CalculationSummary {
  id: number
  calculatedAt: string
  feasible: boolean
  reasons: Coded[]
  routeLengthNm: number | null
  requiredFuelLb: number | null
  bingoFuelLb: number | null
  jokerFuelLb: number | null
  windSpeedKt: number
  fallbackUsed: boolean
}

/** Tüm görevleri kapsayan hesap geçmişinin satırı (REQ-CALC-14). */
export interface CalculationHistoryItem {
  id: number
  missionId: number
  missionName: string
  calculatedAt: string
  feasible: boolean
  requiredFuelLb: number | null
  routeLengthNm: number | null
  fallbackUsed: boolean
}

/** Tarihler "YYYY-AA-GG" biçiminde, iki uç da dahil; boş metin: sınır yok. */
export interface CalculationFilter {
  result: 'all' | 'feasible' | 'infeasible'
  from: string
  to: string
}

export interface Review {
  id: number
  decision: ReviewDecision
  note: string | null
  pilotRank: string
  pilotName: string
  createdAt: string
}

export interface PilotMissionDetail {
  mission: MissionDetail
  latestCalculation: Calculation | null
  reviews: Review[]
}

/** Uçuş kartı listesi satırı (REQ-KNEE-02); yakıt eşikleri son hesaptandır. */
export interface Kneeboard {
  missionId: number
  missionName: string
  aircraftTailNumber: string | null
  aircraftTypeName: string | null
  approvedAt: string | null
  bingoFuelLb: number | null
  jokerFuelLb: number | null
}

export interface LoadoutPreview {
  totalDragIndex: number
  grossWeightLb: number
  fuelFlowLbPerHr: number
  warnings: string[]
}

export interface Pilot {
  id: number
  rank: string
  fullName: string
}

/** /api/catalog/aircraft-types/{id}: tip + istasyonlar + her istasyonun uyumlu yükleri. */
export interface AircraftTypeDetail {
  aircraftType: AircraftType
  hardpoints: { hardpoint: Hardpoint; compatibleMunitions: Munition[] }[]
}

/** Arayüzde gösterilen Türkçe etiketler. */
export const MISSION_STATUS_LABELS: Record<MissionStatus, string> = {
  DRAFT: 'Taslak',
  PENDING_REVIEW: 'İncelemede',
  APPROVED: 'Onaylandı',
  REVISION_REQUESTED: 'Revizyon İstendi',
}

const MISSION_STATUS_TONES: Record<MissionStatus, BadgeTone> = {
  DRAFT: 'muted',
  PENDING_REVIEW: 'muted',
  APPROVED: 'ok',
  REVISION_REQUESTED: 'warn',
}

/** İncelemede: planlamacı için nötr (sıra pilotta), pilot için amber (sıra onda). */
export function missionStatusTone(status: MissionStatus, forPilot = false): BadgeTone {
  if (forPilot && status === 'PENDING_REVIEW') return 'warn'
  return MISSION_STATUS_TONES[status]
}

export const WAYPOINT_TYPE_LABELS: Record<WaypointType, string> = {
  BASE: 'Üs',
  IP: 'Giriş Noktası',
  TARGET: 'Görev Noktası',
}

export const REVIEW_DECISION_LABELS: Record<ReviewDecision, string> = {
  APPROVE: 'Onaylandı',
  REVISION: 'Revizyon istendi',
}

/** Planlamacının düzenleyebildiği durumlar (backend MissionAccess.EDITABLE_STATUSES ile aynı). */
export const EDITABLE_STATUSES: MissionStatus[] = ['DRAFT', 'REVISION_REQUESTED']
