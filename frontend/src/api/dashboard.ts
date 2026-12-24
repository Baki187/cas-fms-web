import type { AdminDashboard, PilotDashboard, PlannerDashboard, SuperAdminDashboard } from '../types/dashboard'
import { api } from './client'

/** Her uç yalnızca kendi rolüne açıktır (REQ-DASH-02). */
export const dashboardApi = {
  superAdmin: () => api.get<SuperAdminDashboard>('/api/super-admin/dashboard'),
  admin: () => api.get<AdminDashboard>('/api/admin/dashboard'),
  planner: () => api.get<PlannerDashboard>('/api/planner/dashboard'),
  pilot: () => api.get<PilotDashboard>('/api/pilot/dashboard'),
}
