import type { HealthResponse } from '../types/health'
import { apiFetch } from './client'

export function getHealth(): Promise<HealthResponse> {
  return apiFetch<HealthResponse>('/api/health')
}
