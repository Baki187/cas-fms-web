import { useState } from 'react'
import type { FormEvent } from 'react'
import { profileApi } from '../api/profile'
import type { PasswordChange } from '../api/profile'
import Page from '../components/Page'
import Panel from '../components/mission/Panel'
import { btnPrimary, inputBase, kebab, labelClass } from '../components/ui'
import { useToast } from '../context/ToastContext'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import { ROLE_LABELS } from '../types/auth'

const EMPTY: PasswordChange = { currentPassword: '', newPassword: '', newPasswordConfirm: '' }

const PASSWORD_FIELDS: { name: keyof PasswordChange; label: string; autoComplete: string }[] = [
  { name: 'currentPassword', label: 'Mevcut parola', autoComplete: 'current-password' },
  { name: 'newPassword', label: 'Yeni parola (en az 8 karakter)', autoComplete: 'new-password' },
  { name: 'newPasswordConfirm', label: 'Yeni parola (tekrar)', autoComplete: 'new-password' },
]

/** /profile — Profilim (tüm roller, REQ-USER-06). */
export default function ProfilePage() {
  const { data, loading, error } = useApiData(profileApi.get)
  const formErrors = useFormErrors()

  return (
    <Page title="Profilim" error={formErrors.message ?? error} onDismissError={formErrors.message ? formErrors.clear : undefined}>
      <div className="max-w-xl space-y-6">
        <Panel title="Bilgilerim">
          {loading && !data && <p className="font-mono text-xs tracking-wider text-muted">YÜKLENİYOR…</p>}
          {data && (
            <dl className="space-y-2 text-sm">
              <Info label="Sicil no" value={data.serviceNumber} testId="profile-service-number" mono />
              <Info label="Ad soyad" value={data.fullName} testId="profile-full-name" />
              <Info label="Rütbe" value={data.rank} testId="profile-rank" />
              <Info label="Rol" value={ROLE_LABELS[data.role]} testId="profile-role" />
            </dl>
          )}
        </Panel>
        <PasswordForm formErrors={formErrors} />
      </div>
    </Page>
  )
}

function Info({ label, value, testId, mono = false }: { label: string; value: string; testId: string; mono?: boolean }) {
  return (
    <div className="flex gap-4">
      <dt className="w-24 shrink-0 text-muted">{label}</dt>
      <dd data-testid={testId} className={mono ? 'font-mono' : ''}>
        {value}
      </dd>
    </div>
  )
}

/** Kurallar sunucuda denetlenir; alan hataları ilgili alanın altında görünür. */
function PasswordForm({ formErrors }: { formErrors: ReturnType<typeof useFormErrors> }) {
  const showToast = useToast()
  const [values, setValues] = useState<PasswordChange>(EMPTY)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    formErrors.clear()
    setSubmitting(true)
    try {
      await profileApi.changePassword(values)
      setValues(EMPTY)
      showToast('Parola değiştirildi')
    } catch (e) {
      formErrors.setFromError(e)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Panel title="Parola Değiştir">
      <form onSubmit={handleSubmit} noValidate>
        {PASSWORD_FIELDS.map(({ name, label, autoComplete }) => {
          const id = `profile-${kebab(name)}`
          const error = formErrors.fieldErrors[name]
          return (
            <div key={name}>
              <label htmlFor={id} className={labelClass}>
                {label}
              </label>
              <input
                id={id}
                data-testid={id}
                type="password"
                autoComplete={autoComplete}
                value={values[name]}
                onChange={(e) => setValues((prev) => ({ ...prev, [name]: e.target.value }))}
                className={`${inputBase} ${error ? 'border-danger' : 'border-line'}`}
              />
              <p data-testid={`${id}-error`} className="mb-3 mt-1 min-h-4 text-xs text-danger">
                {error}
              </p>
            </div>
          )
        })}
        <p className="mb-4 text-xs text-muted">Parola değişince diğer cihazlardaki oturumlarınız kapatılır.</p>
        <button type="submit" data-testid="profile-password-submit" disabled={submitting} className={btnPrimary}>
          {submitting ? 'Kaydediliyor…' : 'Parolayı Değiştir'}
        </button>
      </form>
    </Panel>
  )
}
