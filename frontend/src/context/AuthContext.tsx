import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import * as authApi from '../api/auth'
import { setUnauthorizedHandler } from '../api/client'
import type { CurrentUser, LoginRequest } from '../types/auth'

interface AuthState {
  /** Oturumdaki kullanıcı; giriş yapılmamışsa null. */
  user: CurrentUser | null
  /** Uygulama açılışında /api/auth/me cevabı beklenirken true. */
  loading: boolean
  login: (request: LoginRequest) => Promise<CurrentUser>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthState | null>(null)

/** Oturum bilgisini tutar. Açılışta /api/auth/me ile mevcut oturum yüklenir (sayfa yenilense de korunur). */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [loading, setLoading] = useState(true)

  // Herhangi bir API çağrısı 401 dönerse oturum düşmüştür → kullanıcı temizlenir, ProtectedRoute /login'e yönlendirir
  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    return () => setUnauthorizedHandler(null)
  }, [])

  useEffect(() => {
    authApi
      .getCurrentUser()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setLoading(false))
  }, [])

  const login = useCallback(async (request: LoginRequest) => {
    const loggedIn = await authApi.login(request)
    setUser(loggedIn)
    return loggedIn
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      setUser(null)
    }
  }, [])

  return <AuthContext.Provider value={{ user, loading, login, logout }}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth, AuthProvider içinde kullanılmalı')
  }
  return context
}
