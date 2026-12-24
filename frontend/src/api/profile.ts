import type { CurrentUser } from '../types/auth'
import { api } from './client'

export interface PasswordChange {
  currentPassword: string
  newPassword: string
  newPasswordConfirm: string
}

export const profileApi = {
  get: () => api.get<CurrentUser>('/api/profile'),
  changePassword: (body: PasswordChange) => api.post<CurrentUser>('/api/profile/password', body),
}
