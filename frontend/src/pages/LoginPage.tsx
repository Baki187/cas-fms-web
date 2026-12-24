import { useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import LoadingScreen from '../components/LoadingScreen'
import ServerStatus from '../components/ServerStatus'
import { useAuth } from '../context/AuthContext'
import { ROLE_HOME } from '../types/auth'

interface FieldErrors {
  serviceNumber?: string
  password?: string
}

/** İstemci tarafı kontrol (REQ-AUTH-01). Sunucudaki LoginRequest kurallarıyla aynıdır. */
function validate(serviceNumber: string, password: string): FieldErrors {
  const errors: FieldErrors = {}
  if (serviceNumber.trim() === '') {
    errors.serviceNumber = 'Sicil numarası zorunludur'
  } else if (!/^\d{6,10}$/.test(serviceNumber)) {
    errors.serviceNumber = 'Sicil numarası 6–10 haneli rakamlardan oluşmalıdır'
  }
  if (password === '') {
    errors.password = 'Parola zorunludur'
  }
  return errors
}

export default function LoginPage() {
  const { user, loading, closedByMaintenance, login } = useAuth()
  const navigate = useNavigate()
  const [serviceNumber, setServiceNumber] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [serverError, setServerError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  if (loading) {
    return <LoadingScreen />
  }
  // Zaten giriş yapmış kullanıcı kendi sayfasına yönlendirilir
  if (user) {
    return <Navigate to={ROLE_HOME[user.role]} replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setServerError(null)

    const errors = validate(serviceNumber, password)
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) {
      return // istemci tarafı hata varsa istek atılmaz
    }

    setSubmitting(true)
    try {
      const loggedIn = await login({ serviceNumber, password })
      navigate(ROLE_HOME[loggedIn.role], { replace: true })
    } catch (error) {
      if (error instanceof ApiError) {
        setServerError(Object.values(error.fieldErrors)[0] ?? error.message)
      } else {
        setServerError('Sunucuya ulaşılamadı')
      }
    } finally {
      setSubmitting(false)
    }
  }

  const inputClass =
    'w-full border bg-bg px-3 py-2 font-mono text-fg outline-none focus:border-accent'

  return (
    <main className="flex min-h-full flex-col items-center justify-center px-4">
      <div className="w-full max-w-sm">
        <header className="mb-8 text-center">
          <h1 className="font-mono text-4xl font-bold tracking-[0.3em] text-accent">CAS-FMS</h1>
          <p className="mt-3 text-sm text-muted">
            Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi
          </p>
        </header>

        <form onSubmit={handleSubmit} noValidate className="border border-line bg-panel p-6">
          {closedByMaintenance && !serverError && (
            <div
              data-testid="maintenance-message"
              role="status"
              className="mb-4 border border-warn bg-warn/10 px-3 py-2 text-sm text-warn"
            >
              Sistem bakımda. Lütfen daha sonra tekrar deneyin.
            </div>
          )}
          {serverError && (
            <div
              data-testid="login-error"
              role="alert"
              className="mb-4 border border-danger bg-danger/10 px-3 py-2 text-sm text-danger"
            >
              {serverError}
            </div>
          )}

          <label htmlFor="serviceNumber" className="mb-1 block text-xs uppercase tracking-wider text-muted">
            Sicil No
          </label>
          <input
            id="serviceNumber"
            name="serviceNumber"
            type="text"
            inputMode="numeric"
            autoComplete="username"
            data-testid="login-service-number"
            value={serviceNumber}
            onChange={(e) => setServiceNumber(e.target.value)}
            className={`${inputClass} ${fieldErrors.serviceNumber ? 'border-danger' : 'border-line'}`}
          />
          <p data-testid="login-service-number-error" className="mb-4 mt-1 min-h-4 text-xs text-danger">
            {fieldErrors.serviceNumber}
          </p>

          <label htmlFor="password" className="mb-1 block text-xs uppercase tracking-wider text-muted">
            Parola
          </label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="current-password"
            data-testid="login-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className={`${inputClass} ${fieldErrors.password ? 'border-danger' : 'border-line'}`}
          />
          <p data-testid="login-password-error" className="mb-4 mt-1 min-h-4 text-xs text-danger">
            {fieldErrors.password}
          </p>

          <button
            type="submit"
            data-testid="login-submit"
            disabled={submitting}
            className="w-full border border-accent bg-accent/10 py-2 font-mono font-bold uppercase tracking-widest text-accent hover:bg-accent hover:text-bg disabled:opacity-50"
          >
            {submitting ? 'Giriş yapılıyor…' : 'Giriş'}
          </button>
        </form>

        <footer className="mt-6 flex justify-center">
          <ServerStatus />
        </footer>
      </div>
    </main>
  )
}
