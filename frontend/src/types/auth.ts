export type Role = 'ADMIN' | 'PLANNER' | 'PILOT'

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
  ADMIN: 'Sistem Yöneticisi',
  PLANNER: 'Planlama Subayı',
  PILOT: 'Pilot',
}

/** Her rolün giriş sonrası ana sayfası. */
export const ROLE_HOME: Record<Role, string> = {
  ADMIN: '/admin',
  PLANNER: '/planner',
  PILOT: '/pilot',
}
