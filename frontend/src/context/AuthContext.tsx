import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import * as authApi from '../api/auth'
import { setMaintenanceHandler, setUnauthorizedHandler } from '../api/client'
import type { CurrentUser, LoginRequest } from '../types/auth'

interface AuthState {
  /** Oturumdaki kullanıcı; giriş yapılmamışsa null. */
  user: CurrentUser | null
  /** Uygulama açılışında /api/auth/me cevabı beklenirken true. */
  loading: boolean
  /** Oturum bakım modu yüzünden kapatıldıysa true; giriş sayfası bilgi mesajı gösterir. */
  closedByMaintenance: boolean
  login: (request: LoginRequest) => Promise<CurrentUser>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthState | null>(null)

/** Oturum bilgisini tutar. Açılışta /api/auth/me ile mevcut oturum yüklenir (sayfa yenilense de korunur). */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [loading, setLoading] = useState(true)
  const [closedByMaintenance, setClosedByMaintenance] = useState(false)

  // Herhangi bir API çağrısı 401 dönerse oturum düşmüştür → kullanıcı temizlenir, ProtectedRoute /login'e yönlendirir
  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    return () => setUnauthorizedHandler(null)
  }, [])

  // Bakım modu (503): oturum sunucuda da kapatılır, ProtectedRoute /login'e yönlendirir (REQ-SYS-02)
  useEffect(() => {
    let closing = false // aynı anda birden fazla istek 503 dönebilir; tek çıkış yeter
    setMaintenanceHandler(() => {
      if (closing) return
      closing = true
      authApi
        .logout()
        .catch(() => undefined)
        .finally(() => {
          closing = false
          setClosedByMaintenance(true)
          setUser(null)
        })
    })
    return () => setMaintenanceHandler(null)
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
    setClosedByMaintenance(false)
    return loggedIn
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      setUser(null)
    }
  }, [])

  return (
    <AuthContext.Provider value={{ user, loading, closedByMaintenance, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth, AuthProvider içinde kullanılmalı')
  }
  return context
}
