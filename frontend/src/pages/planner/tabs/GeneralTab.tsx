import { useEffect, useState } from 'react'
import { ApiError } from '../../../api/client'
import { plannerApi } from '../../../api/missions'
import ConfirmDialog from '../../../components/ConfirmDialog'
import FormFields, { toRequestBody } from '../../../components/FormFields'
import type { FieldDef } from '../../../components/FormFields'
import Button from '../../../components/ui/Button'
import Panel from '../../../components/ui/Panel'
import { useDraft } from '../../../hooks/useDraft'
import type { AircraftTypeDetail, Calculation } from '../../../types/mission'
import { formatDateTime, formatNm } from '../../../utils/format'
import type { Catalog, EditTabProps } from './types'

const ASSIGNMENT_HINT = 'Pilota göndermek için gerekir'

interface GeneralTabProps extends EditTabProps {
  catalog: Catalog
  typeDetail: AircraftTypeDetail | null
  latest: Calculation | null
  /** Görev son hesaptan sonra değişti mi? */
  stale: boolean
}

/** Genel bilgiler (REQ-MSN-02): ad, bekleme süresi, uçak, pilot; yanında görevin özeti. */
export default function GeneralTab({
  mission,
  catalog,
  typeDetail,
  latest,
  stale,
  readOnly,
  onSaved,
  onDirtyChange,
  onError,
  clearError,
}: GeneralTabProps) {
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
    { name: 'loiterMinutes', label: 'Bekleme süresi', type: 'number', unit: 'dk', hint: 'Görev noktası üzerinde, 0–240' },
    {
      name: 'aircraftId',
      label: 'Uçak',
      type: 'select',
      numeric: true,
      hint: ASSIGNMENT_HINT,
      options: catalog.aircraft.map((a) => ({
        value: String(a.id),
        label: `${a.tailNumber}, ${a.aircraftTypeName}, ${a.squadronName}`,
      })),
    },
    { name: 'pilotId', label: 'Pilot', type: 'select', numeric: true, hint: ASSIGNMENT_HINT, options: pilotOptions },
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

  const stationCount = typeDetail?.hardpoints.length
  const summary: [string, string][] = [
    ['Uçak tipi', mission.aircraft?.aircraftTypeName ?? '—'],
    ['Dolu istasyon', stationCount == null ? '—' : `${mission.loadouts.length} / ${stationCount}`],
    ['Rota noktası', String(mission.waypoints.length)],
    ['Kısıtlı bölge', String(mission.threatSites.length)],
    ['Son hesap', latest ? formatDateTime(latest.calculatedAt) : 'Henüz yok'],
    ['Rota uzunluğu', formatNm(latest?.routeLengthNm)],
  ]

  return (
    <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
      <Panel title="Görev bilgileri">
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
          <Button variant="primary" data-testid="mission-general-save-button" disabled={readOnly || saving || !dirty} onClick={requestSave}>
            {saving ? 'Kaydediliyor…' : 'Kaydet'}
          </Button>
        </div>
      </Panel>

      <Panel title="Görev özeti">
        <dl data-testid="mission-summary" className="divide-y divide-line border-t border-line">
          {summary.map(([label, value]) => (
            <div key={label} className="flex items-baseline justify-between gap-4 py-2">
              <dt className="text-muted">{label}</dt>
              <dd className="num text-right font-semibold">{value}</dd>
            </div>
          ))}
        </dl>
        {latest && stale && <p className="text-small text-warn">Görev son hesaptan sonra değişti.</p>}
      </Panel>

      {confirmTypeChange && (
        <ConfirmDialog
          title="Uçak tipi değişiyor"
          message="Uçak tipi değişirse mevcut yükleme silinecek. Devam edilsin mi?"
          confirmLabel="Devam"
          onConfirm={save}
          onCancel={() => setConfirmTypeChange(false)}
        />
      )}
    </div>
  )
}
