import { useState } from 'react'
import type { FormEvent } from 'react'
import { profileApi } from '../api/profile'
import type { PasswordChange } from '../api/profile'
import Page from '../components/Page'
import Button from '../components/ui/Button'
import Field, { describedBy } from '../components/ui/Field'
import Loading from '../components/ui/Loading'
import Panel from '../components/ui/Panel'
import { inputClass, kebab } from '../components/ui/styles'
import { useToast } from '../context/ToastContext'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import { ROLE_LABELS } from '../types/auth'

const EMPTY: PasswordChange = { currentPassword: '', newPassword: '', newPasswordConfirm: '' }

const PASSWORD_FIELDS: { name: keyof PasswordChange; label: string; autoComplete: string; hint?: string }[] = [
  { name: 'currentPassword', label: 'Mevcut parola', autoComplete: 'current-password' },
  { name: 'newPassword', label: 'Yeni parola', autoComplete: 'new-password', hint: 'En az 8 karakter' },
  { name: 'newPasswordConfirm', label: 'Yeni parola (tekrar)', autoComplete: 'new-password' },
]

/** /profile — Profilim (tüm roller, REQ-USER-06). */
export default function ProfilePage() {
  const { data, loading, error } = useApiData(profileApi.get)
  const formErrors = useFormErrors()

  return (
    <Page title="Profilim" error={formErrors.message ?? error} onDismissError={formErrors.message ? formErrors.clear : undefined}>
      <div className="grid items-start gap-4 xl:grid-cols-2">
        <Panel title="Bilgilerim">
          {loading && !data && <Loading rows={4} />}
          {data && (
            <dl className="divide-y divide-line border-y border-line">
              <Info label="Sicil no" value={data.serviceNumber} testId="profile-service-number" />
              <Info label="Rütbe" value={data.rank} testId="profile-rank" />
              <Info label="Ad soyad" value={data.fullName} testId="profile-full-name" />
              <Info label="Rol" value={ROLE_LABELS[data.role]} testId="profile-role" />
            </dl>
          )}
        </Panel>
        <PasswordForm formErrors={formErrors} />
      </div>
    </Page>
  )
}

function Info({ label, value, testId }: { label: string; value: string; testId: string }) {
  return (
    <div className="flex items-baseline gap-4 py-2.5">
      <dt className="w-28 shrink-0 text-muted">{label}</dt>
      <dd data-testid={testId} className="num text-sub font-semibold">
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
    <Panel title="Parola değiştir">
      <form onSubmit={handleSubmit} noValidate>
        {PASSWORD_FIELDS.map(({ name, label, autoComplete, hint }) => {
          const id = `profile-${kebab(name)}`
          const error = formErrors.fieldErrors[name]
          return (
            <Field key={name} id={id} label={label} hint={hint} error={error}>
              <input
                id={id}
                data-testid={id}
                type="password"
                autoComplete={autoComplete}
                value={values[name]}
                onChange={(e) => setValues((prev) => ({ ...prev, [name]: e.target.value }))}
                className={`${inputClass} w-full`}
                {...describedBy(id, error, hint)}
              />
            </Field>
          )
        })}
        <div className="flex flex-wrap items-center justify-between gap-4">
          <p className="text-small text-muted">Parola değişince diğer cihazlardaki oturumlarınız kapatılır.</p>
          <Button type="submit" variant="primary" data-testid="profile-password-submit" disabled={submitting}>
            {submitting ? 'Kaydediliyor…' : 'Parolayı değiştir'}
          </Button>
        </div>
      </form>
    </Panel>
  )
}
