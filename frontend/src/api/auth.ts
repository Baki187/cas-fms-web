import type { CurrentUser, LoginRequest } from '../types/auth'
import { apiFetch } from './client'

export function login(request: LoginRequest): Promise<CurrentUser> {
  return apiFetch<CurrentUser>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(request),
  })
}

export function logout(): Promise<void> {
  return apiFetch<void>('/api/auth/logout', { method: 'POST' })
}

export function getCurrentUser(): Promise<CurrentUser> {
  return apiFetch<CurrentUser>('/api/auth/me')
}
