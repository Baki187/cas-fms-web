import type { AuditLog } from './admin'
import type { Role } from './auth'
import type { MissionStatus, MissionSummary } from './mission'

/** Pano DTO'larının TypeScript karşılıkları (bkz. /v3/api-docs). */

export interface SuperAdminDashboard {
  userCounts: { role: Role; active: number; suspended: number }[]
  maintenanceMode: boolean
  announcementActive: boolean
  announcementText: string
  recentAuditLogs: AuditLog[]
}

export interface AdminDashboard {
  aircraftTypeCount: number
  aircraftCount: number
  munitionCount: number
  zoneTypeCount: number
  stationsWithoutMunitionCount: number
  recentAuditLogs: AuditLog[]
}

export interface PlannerDashboard {
  statusCounts: Record<MissionStatus, number>
  revisionMissions: { id: number; name: string; note: string | null }[]
  recentCalculations: {
    id: number
    missionId: number
    missionName: string
    feasible: boolean
    calculatedAt: string
  }[]
}

export interface PilotDashboard {
  pendingCount: number
  pendingMissions: MissionSummary[]
  approvedCount: number
  lastApproved: { id: number; name: string; bingoFuelLb: number | null; jokerFuelLb: number | null } | null
}
