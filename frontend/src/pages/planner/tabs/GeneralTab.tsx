import { useEffect, useState } from 'react'
import { ApiError } from '../../../api/client'
import { plannerApi } from '../../../api/missions'
import ConfirmDialog from '../../../components/ConfirmDialog'
import FormFields, { toRequestBody } from '../../../components/FormFields'
import type { FieldDef } from '../../../components/FormFields'
import { btnPrimary } from '../../../components/ui'
import { useDraft } from '../../../hooks/useDraft'
import type { Catalog, EditTabProps } from './types'

/** Genel bilgiler (REQ-MSN-02): ad, uçak, pilot, bekleme süresi. */
export default function GeneralTab({ mission, catalog, readOnly, onSaved, onDirtyChange, onError, clearError }: EditTabProps & { catalog: Catalog }) {
  const { draft, setDraft, dirty, resetOnNextBaseline } = useDraft({
    name: mission.name,
    aircraftId: mission.aircraft ? String(mission.aircraft.id) : '',
    pilotId: mission.pilot ? String(mission.pilot.id) : '',
    loiterMinutes: String(mission.loiterMinutes),
  })
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)
  const [confirmTypeChange, setConfirmTypeChange] = useState(false)

  useEffect(() => onDirtyChange(dirty), [dirty, onDirtyChange])

  // Atanmış pilot sonradan askıya alındıysa katalogda yoktur; seçili değer kaybolmasın diye listeye eklenir
  const pilotOptions = catalog.pilots.map((p) => ({ value: String(p.id), label: `${p.rank} ${p.fullName}` }))
  if (mission.pilot && !catalog.pilots.some((p) => p.id === mission.pilot!.id)) {
    pilotOptions.push({
      value: String(mission.pilot.id),
      label: `${mission.pilot.rank} ${mission.pilot.fullName} (aktif değil)`,
    })
  }

  const fields: FieldDef[] = [
    { name: 'name', label: 'Görev adı', type: 'text' },
    {
      name: 'aircraftId',
      label: 'Uçak',
      type: 'select',
      numeric: true,
      optional: true,
      options: catalog.aircraft.map((a) => ({
        value: String(a.id),
        label: `${a.tailNumber} — ${a.aircraftTypeName} — ${a.squadronName}`,
      })),
    },
    { name: 'pilotId', label: 'Pilot', type: 'select', numeric: true, optional: true, options: pilotOptions },
    { name: 'loiterMinutes', label: 'Bekleme süresi (dk)', type: 'number', placeholder: '0–240' },
  ]

  const newAircraft = catalog.aircraft.find((a) => String(a.id) === draft.aircraftId)
  const typeChanges =
    mission.aircraft != null && newAircraft != null && newAircraft.aircraftTypeId !== mission.aircraft.aircraftTypeId

  function requestSave() {
    if (typeChanges) setConfirmTypeChange(true)
    else void save()
  }

  async function save() {
    setConfirmTypeChange(false)
    setSaving(true)
    setFieldErrors({})
    clearError()
    try {
      const updated = await plannerApi.update(mission.id, toRequestBody(fields, draft))
      resetOnNextBaseline()
      onSaved(updated, 'Genel bilgiler kaydedildi')
    } catch (e) {
      if (e instanceof ApiError) setFieldErrors(e.fieldErrors)
      onError(e)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="max-w-3xl">
      <fieldset disabled={readOnly}>
        <FormFields
          resource="mission"
          fields={fields}
          values={draft}
          errors={fieldErrors}
          onChange={(name, value) => setDraft((prev) => ({ ...prev, [name]: value }))}
        />
      </fieldset>
      <div className="flex justify-end">
        <button
          type="button"
          data-testid="mission-general-save-button"
          disabled={readOnly || saving || !dirty}
          onClick={requestSave}
          className={btnPrimary}
        >
          {saving ? 'Kaydediliyor…' : 'Kaydet'}
        </button>
      </div>

      {confirmTypeChange && (
        <ConfirmDialog
          title="Uçak Tipi Değişiyor"
          message="Uçak tipi değişirse mevcut yükleme silinecek. Devam edilsin mi?"
          confirmLabel="Devam"
          onConfirm={save}
          onCancel={() => setConfirmTypeChange(false)}
        />
      )}
    </div>
  )
}
