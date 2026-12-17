import type { AirBase, Aircraft, ThreatType } from '../types/admin'
import type {
  AircraftTypeDetail,
  Calculation,
  CalculationSummary,
  LoadoutPreview,
  MissionDetail,
  MissionSummary,
  Pilot,
  PilotMissionDetail,
  Review,
  ReviewDecision,
} from '../types/mission'
import { api } from './client'

/** Katalog: tüm giriş yapmış roller okuyabilir. */
export const catalogApi = {
  aircraft: () => api.get<Aircraft[]>('/api/catalog/aircraft'),
  aircraftType: (id: number) => api.get<AircraftTypeDetail>(`/api/catalog/aircraft-types/${id}`),
  threatTypes: () => api.get<ThreatType[]>('/api/catalog/threat-types'),
  airBases: () => api.get<AirBase[]>('/api/catalog/air-bases'),
  /** Yalnızca aktif pilotlar. */
  pilots: () => api.get<Pilot[]>('/api/catalog/pilots'),
}

const base = '/api/planner/missions'

export const plannerApi = {
  list: () => api.get<MissionSummary[]>(base),
  get: (id: number) => api.get<MissionDetail>(`${base}/${id}`),
  create: (body: Record<string, unknown>) => api.post<MissionDetail>(base, body),
  update: (id: number, body: Record<string, unknown>) => api.put<MissionDetail>(`${base}/${id}`, body),
  remove: (id: number) => api.delete(`${base}/${id}`),
  replaceLoadout: (id: number, items: { hardpointId: number; munitionId: number }[]) =>
    api.put<MissionDetail>(`${base}/${id}/loadout`, { items }),
  replaceWaypoints: (id: number, points: unknown[]) => api.put<MissionDetail>(`${base}/${id}/waypoints`, { points }),
  replaceThreatSites: (id: number, sites: unknown[]) =>
    api.put<MissionDetail>(`${base}/${id}/threat-sites`, { sites }),
  calculate: (id: number) => api.post<Calculation>(`${base}/${id}/calculate`, {}),
  calculations: (id: number) => api.get<CalculationSummary[]>(`${base}/${id}/calculations`),
  latestCalculation: (id: number) => api.get<Calculation>(`${base}/${id}/calculations/latest`),
  submit: (id: number) => api.post<MissionDetail>(`${base}/${id}/submit`, {}),
  reviews: (id: number) => api.get<Review[]>(`${base}/${id}/reviews`),
  previewLoadout: (aircraftTypeId: number, items: { hardpointId: number; munitionId: number }[]) =>
    api.post<LoadoutPreview>('/api/planner/loadout/preview', { aircraftTypeId, items }),
}

export const pilotApi = {
  list: () => api.get<MissionSummary[]>('/api/pilot/missions'),
  get: (id: number) => api.get<PilotMissionDetail>(`/api/pilot/missions/${id}`),
  review: (id: number, decision: ReviewDecision, note: string | null) =>
    api.post<Review>(`/api/pilot/missions/${id}/review`, { decision, note }),
  kneeboardUrl: (id: number) => `/api/pilot/missions/${id}/kneeboard.pdf`,
}
