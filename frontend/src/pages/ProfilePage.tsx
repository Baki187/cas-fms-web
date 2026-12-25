import { useState } from 'react'
import type { FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import { profileApi } from '../api/profile'
import type { PasswordChange } from '../api/profile'
import Page from '../components/Page'
import Button from '../components/ui/Button'
import Field, { describedBy } from '../components/ui/Field'
import Loading from '../components/ui/Loading'
import Notice from '../components/ui/Notice'
import Panel from '../components/ui/Panel'
import Switch from '../components/ui/Switch'
import Tabs from '../components/ui/Tabs'
import { inputClass, kebab, selectClass } from '../components/ui/styles'
import { useBreadcrumb } from '../context/BreadcrumbContext'
import { usePreferences } from '../context/PreferencesContext'
import { useToast } from '../context/ToastContext'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import { ROLE_LABELS } from '../types/auth'
import type { Preferences, TableDensity } from '../utils/preferences'

type TabKey = 'account' | 'ui'

const TABS: { key: TabKey; label: string }[] = [
  { key: 'account', label: 'Hesap bilgileri' },
  { key: 'ui', label: 'Arayüz ayarları' },
]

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
  // Sekme adrestedir: kullanıcı menüsündeki "Arayüz ayarları" doğrudan ikinci sekmeyi açar
  const [searchParams, setSearchParams] = useSearchParams()
  const tab: TabKey = searchParams.get('tab') === 'ui' ? 'ui' : 'account'
  useBreadcrumb(tab === 'ui' ? 'Arayüz ayarları' : undefined)

  return (
    <Page title="Profilim" error={formErrors.message ?? error} onDismissError={formErrors.message ? formErrors.clear : undefined}>
      <Tabs
        prefix="profile-tab"
        label="Profil bölümleri"
        tabs={TABS}
        selected={tab}
        onSelect={(key) => setSearchParams(key === 'ui' ? { tab: key } : {}, { replace: true })}
      />
      {tab === 'ui' && <UiSettings />}
      <div className={`items-start gap-4 xl:grid-cols-2 ${tab === 'account' ? 'grid' : 'hidden'}`}>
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

/** Değişiklik hemen saklanır; Kaydet butonu yoktur. */
function UiSettings() {
  const { preferences, update } = usePreferences()
  const showToast = useToast()
  const [saveFailed, setSaveFailed] = useState(false)

  function change(patch: Partial<Preferences>) {
    const saved = update(patch)
    setSaveFailed(!saved)
    if (saved) showToast('Arayüz ayarı kaydedildi')
  }

  return (
    <Panel title="Arayüz ayarları" className="max-w-3xl">
      {saveFailed && (
        <Notice tone="warn" testId="profile-setting-error" role="alert" className="mb-4">
          Tarayıcı ayarı saklayamadı; değişiklik sayfa yenilenince kaybolur.
        </Notice>
      )}
      <Switch
        label="Menü açılışta daraltılmış"
        description="Uygulama bir sonraki açılışında yalnızca menü ikonlarıyla gelir."
        testId="profile-setting-sidebar-collapsed"
        tone="action"
        checked={preferences.sidebarCollapsed}
        onToggle={(on) => change({ sidebarCollapsed: on })}
      />
      <div className="mt-4 flex items-center justify-between gap-6 border-t border-line pt-4">
        <div>
          <label htmlFor="profile-setting-table-density" className="font-medium">
            Tablo yoğunluğu
          </label>
          <p className="text-small text-muted">Liste tablolarının satır yüksekliği.</p>
        </div>
        <select
          id="profile-setting-table-density"
          data-testid="profile-setting-table-density"
          value={preferences.tableDensity}
          onChange={(e) => change({ tableDensity: e.target.value as TableDensity })}
          className={`${selectClass} w-36`}
        >
          <option value="comfortable">Rahat</option>
          <option value="compact">Sıkı</option>
        </select>
      </div>
      <p className="mt-4 text-small text-muted">Ayarlar yalnızca bu tarayıcıda ve sizin hesabınız için saklanır.</p>
    </Panel>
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
