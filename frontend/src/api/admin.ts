import type {
  AdminUser,
  AirBase,
  Aircraft,
  AircraftType,
  AuditLog,
  Hardpoint,
  Munition,
  Squadron,
  ThreatType,
} from '../types/admin'
import type { Role } from '../types/auth'
import { api } from './client'

/** Standart CRUD uç noktaları (list / create / update / delete). Gövde, form alanlarından üretilen nesnedir. */
export interface CrudApi<T> {
  list: () => Promise<T[]>
  create?: (body: Record<string, unknown>) => Promise<T>
  update?: (id: number, body: Record<string, unknown>) => Promise<T>
  remove?: (id: number) => Promise<void>
}

function crud<T>(basePath: string): Required<CrudApi<T>> {
  return {
    list: () => api.get<T[]>(basePath),
    create: (body) => api.post<T>(basePath, body),
    update: (id, body) => api.put<T>(`${basePath}/${id}`, body),
    remove: (id) => api.delete(`${basePath}/${id}`),
  }
}

// --- Kullanıcılar ve denetim kayıtları ---
export const usersApi = {
  list: () => api.get<AdminUser[]>('/api/admin/users'),
  create: (body: Record<string, unknown>) => api.post<AdminUser>('/api/admin/users', body),
  changeRole: (id: number, role: Role) => api.patch<AdminUser>(`/api/admin/users/${id}/role`, { role }),
  changeStatus: (id: number, active: boolean) =>
    api.patch<AdminUser>(`/api/admin/users/${id}/status`, { active }),
}

export const auditLogsApi = {
  list: () => api.get<AuditLog[]>('/api/admin/audit-logs'),
}

// --- Envanter ---
export const munitionsApi = crud<Munition>('/api/admin/munitions')
export const aircraftTypesApi = crud<AircraftType>('/api/admin/aircraft-types')
export const airBasesApi = crud<AirBase>('/api/admin/air-bases')
export const squadronsApi = crud<Squadron>('/api/admin/squadrons')
export const aircraftApi = crud<Aircraft>('/api/admin/aircraft')
export const threatTypesApi = crud<ThreatType>('/api/admin/threat-types')

/** Bir uçak tipinin istasyonları. Oluşturma tipe bağlı adrese, diğerleri istasyon kimliğine gider. */
export function hardpointsApi(aircraftTypeId: number): Required<CrudApi<Hardpoint>> {
  return {
    list: () => api.get<Hardpoint[]>(`/api/admin/aircraft-types/${aircraftTypeId}/hardpoints`),
    create: (body) => api.post<Hardpoint>(`/api/admin/aircraft-types/${aircraftTypeId}/hardpoints`, body),
    update: (id, body) => api.put<Hardpoint>(`/api/admin/hardpoints/${id}`, body),
    remove: (id) => api.delete(`/api/admin/hardpoints/${id}`),
  }
}

export const compatibilityApi = {
  get: (hardpointId: number) => api.get<Munition[]>(`/api/admin/hardpoints/${hardpointId}/compatibility`),
  replace: (hardpointId: number, munitionIds: number[]) =>
    api.put<Munition[]>(`/api/admin/hardpoints/${hardpointId}/compatibility`, { munitionIds }),
}
