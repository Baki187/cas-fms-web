import { useState } from 'react'
import { settingsApi } from '../../api/system'
import ConfirmDialog from '../../components/ConfirmDialog'
import Page from '../../components/Page'
import { refreshAnnouncement } from '../../components/SystemAnnouncement'
import Button from '../../components/ui/Button'
import Loading from '../../components/ui/Loading'
import Panel from '../../components/ui/Panel'
import { fieldClass, labelClass } from '../../components/ui/styles'
import { errorMessageWithFields } from '../../api/client'
import { useToast } from '../../context/ToastContext'
import { useApiData } from '../../hooks/useApiData'
import { MAX_ANNOUNCEMENT_LENGTH } from '../../types/system'
import type { SettingKey, SystemSetting } from '../../types/system'
import { formatDateTime } from '../../utils/format'

/** /super-admin/settings — Sistem Ayarları: duyuru ve bakım modu (REQ-SYS-01, REQ-SYS-02). */
export default function SystemSettingsPage() {
  const { data, loading, error: loadError, reload } = useApiData(settingsApi.list)
  const showToast = useToast()
  const [saveError, setSaveError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [confirmMaintenance, setConfirmMaintenance] = useState(false)

  async function save(key: SettingKey, value: string, message: string) {
    setBusy(true)
    try {
      await settingsApi.update(key, value)
      setSaveError(null)
      showToast(message)
      if (key !== 'maintenance_mode') refreshAnnouncement()
      await reload()
    } catch (e) {
      setSaveError(errorMessageWithFields(e))
    } finally {
      setBusy(false)
    }
  }

  const find = (key: SettingKey) => data?.find((s) => s.key === key)
  const text = find('announcement_text')
  const active = find('announcement_active')
  const maintenance = find('maintenance_mode')

  return (
    <Page title="Sistem ayarları" section="Sistem" error={saveError ?? loadError} onDismissError={saveError ? () => setSaveError(null) : undefined}>
      {loading && !data && <Loading />}
      {text && active && maintenance && (
        <div className="grid items-start gap-4 xl:grid-cols-2">
          <Panel title="Sistem duyurusu">
            <AnnouncementText
              key={text.value}
              saved={text.value}
              busy={busy}
              onSave={(value) => save('announcement_text', value, 'Duyuru metni kaydedildi')}
            />
            <LastChange setting={text} />
            <Switch
              label="Duyuru aktif"
              description="Açıkken metin, giriş yapmış tüm kullanıcıların ekranının üstünde görünür."
              testId="setting-announcement-active"
              checked={active.value === 'true'}
              disabled={busy}
              onToggle={(on) => save('announcement_active', String(on), on ? 'Duyuru yayınlandı' : 'Duyuru kaldırıldı')}
            />
            <LastChange setting={active} />
          </Panel>

          <Panel title="Bakım">
            <Switch
              label="Bakım modu"
              description="Açıkken Süper Yönetici dışındaki kullanıcılar giriş yapamaz, açık oturumlar kapatılır."
              testId="setting-maintenance-mode"
              checked={maintenance.value === 'true'}
              disabled={busy}
              onToggle={(on) =>
                on ? setConfirmMaintenance(true) : save('maintenance_mode', 'false', 'Bakım modu kapatıldı')
              }
            />
            <LastChange setting={maintenance} />
          </Panel>
        </div>
      )}

      {confirmMaintenance && (
        <ConfirmDialog
          title="Bakım modunu aç"
          message="Bakım modu açılırsa Süper Yönetici dışındaki tüm kullanıcılar sistemden çıkarılacak. Devam edilsin mi?"
          confirmLabel="Bakım modunu aç"
          busy={busy}
          onConfirm={async () => {
            await save('maintenance_mode', 'true', 'Bakım modu açıldı')
            setConfirmMaintenance(false)
          }}
          onCancel={() => setConfirmMaintenance(false)}
        />
      )}
    </Page>
  )
}

/** Duyuru metni + karakter sayacı + kaydet. */
function AnnouncementText({ saved, busy, onSave }: { saved: string; busy: boolean; onSave: (value: string) => void }) {
  const [value, setValue] = useState(saved)
  const trimmed = value.trim()

  return (
    <div>
      <label htmlFor="setting-announcement-text" className={labelClass}>
        Duyuru metni
      </label>
      <textarea
        id="setting-announcement-text"
        data-testid="setting-announcement-text"
        rows={3}
        maxLength={MAX_ANNOUNCEMENT_LENGTH}
        value={value}
        onChange={(e) => setValue(e.target.value)}
        className={`${fieldClass} block w-full px-3 py-2`}
      />
      <div className="mt-1 flex items-center justify-between">
        <span data-testid="setting-announcement-counter" className="num text-small text-muted">
          {value.length} / {MAX_ANNOUNCEMENT_LENGTH}
        </span>
        <Button
          variant="primary"
          data-testid="setting-announcement-save-button"
          disabled={busy || trimmed === saved}
          onClick={() => onSave(trimmed)}
        >
          Kaydet
        </Button>
      </div>
    </div>
  )
}

interface SwitchProps {
  label: string
  description: string
  testId: string
  checked: boolean
  disabled: boolean
  onToggle: (on: boolean) => void
}

/** Açık / kapalı anahtarı (`aria-checked`). */
function Switch({ label, description, testId, checked, disabled, onToggle }: SwitchProps) {
  return (
    <div className="mt-4 flex items-center justify-between gap-6 border-t border-line pt-4 first:mt-0 first:border-t-0 first:pt-0">
      <div>
        <div className="font-medium">{label}</div>
        <p className="text-small text-muted">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={label}
        data-testid={testId}
        disabled={disabled}
        onClick={() => onToggle(!checked)}
        className="flex h-10 shrink-0 items-center gap-3 rounded-control px-2 font-display font-semibold enabled:hover:bg-inset disabled:cursor-not-allowed"
      >
        <span className={checked ? 'text-warn' : 'text-muted'}>{checked ? 'Açık' : 'Kapalı'}</span>
        <span
          aria-hidden
          className={`flex h-6 w-11 items-center rounded-full border px-0.5 ${checked ? 'justify-end border-warn bg-warn' : 'border-control bg-bg'}`}
        >
          <span className={`size-4.5 rounded-full ${checked ? 'bg-bg' : 'bg-muted'}`} />
        </span>
      </button>
    </div>
  )
}

function LastChange({ setting }: { setting: SystemSetting }) {
  if (!setting.updatedBy) return null
  return (
    <p className="num mt-1 text-small text-muted">
      Son değişiklik: {setting.updatedBy}, {formatDateTime(setting.updatedAt)}
    </p>
  )
}
