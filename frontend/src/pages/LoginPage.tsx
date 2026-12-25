import { useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import LoadingScreen from '../components/LoadingScreen'
import ServerStatus from '../components/ServerStatus'
import Button from '../components/ui/Button'
import Field, { describedBy } from '../components/ui/Field'
import Notice from '../components/ui/Notice'
import { inputClass } from '../components/ui/styles'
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

  return (
    <main className="grid min-h-full lg:grid-cols-[minmax(26rem,2fr)_3fr]">
      <div className="flex flex-col justify-center border-r border-line bg-panel px-6 py-10 sm:px-14">
        <div className="mx-auto w-full max-w-sm">
          <header className="mb-8">
            <h1 className="font-display text-gauge font-semibold">CAS-FMS</h1>
            <p className="mt-1 text-sub text-muted">Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi</p>
          </header>

          <form onSubmit={handleSubmit} noValidate>
            {closedByMaintenance && !serverError && (
              <Notice tone="warn" testId="maintenance-message" role="status" className="mb-4">
                Sistem bakımda. Lütfen daha sonra tekrar deneyin.
              </Notice>
            )}
            {serverError && (
              <Notice tone="danger" testId="login-error" role="alert" className="mb-4">
                {serverError}
              </Notice>
            )}

            <Field id="serviceNumber" label="Sicil no" error={fieldErrors.serviceNumber} errorTestId="login-service-number-error">
              <input
                id="serviceNumber"
                name="serviceNumber"
                type="text"
                inputMode="numeric"
                autoComplete="username"
                data-testid="login-service-number"
                value={serviceNumber}
                onChange={(e) => setServiceNumber(e.target.value)}
                className={`${inputClass} num h-11! w-full text-sub`}
                {...describedBy('serviceNumber', fieldErrors.serviceNumber)}
              />
            </Field>
            <Field id="password" label="Parola" error={fieldErrors.password} errorTestId="login-password-error">
              <input
                id="password"
                name="password"
                type="password"
                autoComplete="current-password"
                data-testid="login-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className={`${inputClass} h-11! w-full text-sub`}
                {...describedBy('password', fieldErrors.password)}
              />
            </Field>

            <Button type="submit" variant="primary" size="xl" data-testid="login-submit" disabled={submitting} className="mt-2 w-full">
              {submitting ? 'Giriş yapılıyor…' : 'Giriş'}
            </Button>
          </form>

          <footer className="mt-6">
            <ServerStatus />
          </footer>
        </div>
      </div>
      <RangeChart />
    </main>
  )
}

const RINGS = [90, 180, 270, 360]

/** Üs çevresinde mesafe halkaları ve bölgeden kaçan örnek rota: uygulamanın konusunu anlatır, veri değildir. */
function RangeChart() {
  return (
    <div aria-hidden className="relative hidden overflow-hidden lg:block">
      <svg viewBox="0 0 800 800" preserveAspectRatio="xMidYMid slice" className="absolute inset-0 size-full">
        <g className="stroke-line" fill="none" strokeWidth={1.25}>
          {RINGS.map((r) => (
            <circle key={r} cx={400} cy={430} r={r} />
          ))}
          <path d="M400 0V800M0 430H800" strokeDasharray="2 8" />
        </g>
        {Array.from({ length: 36 }, (_, i) => (
          <line
            key={i}
            x1={400}
            y1={70}
            x2={400}
            y2={i % 9 === 0 ? 92 : 80}
            transform={`rotate(${i * 10} 400 430)`}
            className="stroke-control"
            strokeWidth={1.5}
          />
        ))}
        <circle cx={520} cy={290} r={62} className="fill-danger/15 stroke-danger" strokeWidth={1.5} />
        <circle cx={520} cy={290} r={80} fill="none" className="stroke-warn" strokeWidth={1.25} strokeDasharray="6 6" />
        <path d="M400 430L640 200" className="stroke-fg/60" strokeWidth={1.5} strokeDasharray="7 7" fill="none" />
        <path d="M400 430L428 262L500 190L640 200L625 345L400 430" className="stroke-route" strokeWidth={4} strokeLinejoin="round" fill="none" />
        <g className="fill-fg stroke-bg" strokeWidth={2}>
          <rect x={390} y={420} width={20} height={20} />
          <path d="M640 186L654 200L640 214L626 200Z" />
        </g>
      </svg>
    </div>
  )
}
