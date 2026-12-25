export type Role = 'SUPER_ADMIN' | 'ADMIN' | 'PLANNER' | 'PILOT'

export interface CurrentUser {
  id: number
  serviceNumber: string
  fullName: string
  rank: string
  role: Role
}

export interface LoginRequest {
  serviceNumber: string
  password: string
}

/** Arayüzde gösterilen Türkçe rol adları. */
export const ROLE_LABELS: Record<Role, string> = {
  SUPER_ADMIN: 'Süper Yönetici',
  ADMIN: 'Yönetici',
  PLANNER: 'Planlama Subayı',
  PILOT: 'Pilot',
}

/** Her rolün giriş sonrası ana sayfası: kendi panosu (REQ-DASH-01). */
export const ROLE_HOME: Record<Role, string> = {
  SUPER_ADMIN: '/super-admin/dashboard',
  ADMIN: '/admin/dashboard',
  PLANNER: '/planner/dashboard',
  PILOT: '/pilot/dashboard',
}

/** Görevin, rolün kendi ekranındaki adresi; görev ekranı olmayan rollerde null. */
export function missionPath(role: Role, missionId: number): string | null {
  if (role === 'PLANNER') return `/planner/missions/${missionId}`
  if (role === 'PILOT') return `/pilot/missions/${missionId}`
  return null
}
