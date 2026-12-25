import { useCallback, useEffect, useMemo, useState } from 'react'
import { aircraftTypesApi, compatibilityApi, hardpointsApi, munitionsApi } from '../../api/admin'
import CrudSection from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import FormModal from '../../components/FormModal'
import Page from '../../components/Page'
import Button from '../../components/ui/Button'
import EmptyState from '../../components/ui/EmptyState'
import Loading from '../../components/ui/Loading'
import { useToast } from '../../context/ToastContext'
import { useFormErrors } from '../../hooks/useFormErrors'
import type { FormErrors } from '../../hooks/useFormErrors'
import { AIRCRAFT_CATEGORY_LABELS, MUNITION_CATEGORY_LABELS } from '../../types/admin'
import type { AircraftCategory, AircraftType, Hardpoint, Munition } from '../../types/admin'
import { formatExact, formatPosition } from '../../utils/format'

const CATEGORIES = Object.keys(AIRCRAFT_CATEGORY_LABELS) as AircraftCategory[]

const TYPE_FIELDS: FieldDef[] = [
  { name: 'name', label: 'Ad', type: 'text' },
  {
    name: 'category',
    label: 'Kategori',
    type: 'select',
    options: CATEGORIES.map((c) => ({ value: c, label: AIRCRAFT_CATEGORY_LABELS[c] })),
  },
  { name: 'emptyWeightLb', label: 'Boş ağırlık', type: 'number', unit: 'lb' },
  { name: 'mtowLb', label: 'Azami kalkış ağırlığı', type: 'number', unit: 'lb' },
  { name: 'internalFuelLb', label: 'İç yakıt kapasitesi', type: 'number', unit: 'lb' },
  { name: 'baseFuelFlowLbPerHr', label: 'Taban yakıt akışı', type: 'number', unit: 'lb/saat' },
  { name: 'cruiseSpeedKt', label: 'Seyir hızı', type: 'number', unit: 'kt' },
  { name: 'modelFile', label: '3D model dosyası', type: 'text', optional: true, placeholder: 'ör. f16.glb' },
]

const TYPE_COLUMNS: Column<AircraftType>[] = [
  { header: 'Ad', render: (t) => t.name, className: 'font-semibold' },
  { header: 'Kategori', render: (t) => AIRCRAFT_CATEGORY_LABELS[t.category] ?? t.category },
  { header: 'Boş ağ. (lb)', render: (t) => formatExact(t.emptyWeightLb), numeric: true },
  { header: 'MTOW (lb)', render: (t) => formatExact(t.mtowLb), numeric: true },
  { header: 'İç yakıt (lb)', render: (t) => formatExact(t.internalFuelLb), numeric: true },
  { header: 'Yakıt akışı (lb/saat)', render: (t) => formatExact(t.baseFuelFlowLbPerHr), numeric: true },
  { header: 'Seyir (kt)', render: (t) => formatExact(t.cruiseSpeedKt), numeric: true },
]

const HARDPOINT_FIELDS: FieldDef[] = [
  { name: 'stationNo', label: 'İstasyon no', type: 'number' },
  { name: 'maxLoadLb', label: 'Azami yük', type: 'number', unit: 'lb' },
  { name: 'posX', label: 'X konumu', type: 'number', unit: 'm' },
  { name: 'posY', label: 'Y konumu', type: 'number', unit: 'm' },
  { name: 'posZ', label: 'Z konumu', type: 'number', unit: 'm' },
]

const HARDPOINT_COLUMNS: Column<Hardpoint>[] = [
  { header: 'No', render: (h) => h.stationNo, numeric: true },
  { header: 'Azami yük (lb)', render: (h) => formatExact(h.maxLoadLb), numeric: true },
  { header: 'X (m)', render: (h) => formatPosition(h.posX), numeric: true },
  { header: 'Y (m)', render: (h) => formatPosition(h.posY), numeric: true },
  { header: 'Z (m)', render: (h) => formatPosition(h.posZ), numeric: true },
]

/** /admin/aircraft-types — Uçak Tipleri (REQ-INV-03), istasyonları (REQ-INV-04) ve uyumluluk (REQ-INV-02). */
export default function AircraftTypesPage() {
  const pageErrors = useFormErrors()
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [types, setTypes] = useState<AircraftType[]>([])

  // Seçili tip silindiyse seçim temizlenir
  const handleRowsChange = useCallback((rows: AircraftType[]) => {
    setTypes(rows)
    setSelectedId((current) => (current !== null && rows.some((t) => t.id === current) ? current : null))
  }, [])

  const selected = types.find((t) => t.id === selectedId) ?? null

  return (
    <Page title="Uçak tipleri" section="Envanter" error={pageErrors.message} onDismissError={pageErrors.clear}>
      {/* Geniş ekranda liste ve ayrıntı yan yana; 1440'ta yedi sayısal sütun yarım genişliğe sığmaz */}
      <div className="grid items-start gap-4 min-[1760px]:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
        <div className="min-w-0">
          <CrudSection<AircraftType>
            resource="aircraft-type"
            itemLabel="Uçak tipi"
            api={aircraftTypesApi}
            columns={TYPE_COLUMNS}
            fields={TYPE_FIELDS}
            pageErrors={pageErrors}
            emptyMessage="Kayıtlı uçak tipi yok"
            describe={(t) => t.name}
            onRowClick={(t) => setSelectedId(t.id)}
            selectedId={selectedId}
            onRowsChange={handleRowsChange}
          />
        </div>

        {selected ? (
          <div data-testid="aircraft-type-detail" className="min-w-0">
            <HardpointsSection key={selected.id} type={selected} pageErrors={pageErrors} />
          </div>
        ) : (
          <div className="rounded-panel border border-dashed border-line">
            <EmptyState testId="aircraft-type-detail-hint">İstasyonlarını görmek için listeden bir uçak tipi seçin.</EmptyState>
          </div>
        )}
      </div>
    </Page>
  )
}

function HardpointsSection({ type, pageErrors }: { type: AircraftType; pageErrors: FormErrors }) {
  const api = useMemo(() => hardpointsApi(type.id), [type.id])
  const [compatibilityFor, setCompatibilityFor] = useState<Hardpoint | null>(null)

  return (
    <>
      <CrudSection<Hardpoint>
        resource="hardpoint"
        heading={`${type.name} istasyonları`}
        itemLabel="İstasyon"
        api={api}
        columns={HARDPOINT_COLUMNS}
        fields={HARDPOINT_FIELDS}
        pageErrors={pageErrors}
        emptyMessage="Bu tipte tanımlı istasyon yok"
        describe={(h) => `İstasyon ${h.stationNo}`}
        extraActions={(h) => (
          <Button data-testid={`hardpoint-compatibility-${h.id}`} onClick={() => setCompatibilityFor(h)}>
            Uyumluluk
          </Button>
        )}
      />
      {compatibilityFor && (
        <CompatibilityEditor hardpoint={compatibilityFor} onClose={() => setCompatibilityFor(null)} />
      )}
    </>
  )
}

/** Bir istasyona takılabilecek harici yükler: tüm yükler onay kutusu olarak; kaydet → PUT compatibility. */
function CompatibilityEditor({ hardpoint, onClose }: { hardpoint: Hardpoint; onClose: () => void }) {
  const showToast = useToast()
  const errors = useFormErrors()
  const { setFromError } = errors
  const [munitions, setMunitions] = useState<Munition[] | null>(null)
  const [checked, setChecked] = useState<Set<number>>(new Set())
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    Promise.all([munitionsApi.list(), compatibilityApi.get(hardpoint.id)])
      .then(([all, compatible]) => {
        setMunitions(all)
        setChecked(new Set(compatible.map((m) => m.id)))
      })
      .catch(setFromError)
  }, [hardpoint.id, setFromError])

  function toggle(id: number) {
    setChecked((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  async function save() {
    setSaving(true)
    errors.clear()
    try {
      await compatibilityApi.replace(hardpoint.id, [...checked])
      showToast(`İstasyon ${hardpoint.stationNo} uyumluluğu kaydedildi`)
      onClose()
    } catch (e) {
      errors.setFromError(e)
    } finally {
      setSaving(false)
    }
  }

  return (
    <FormModal
      title={`İstasyon ${hardpoint.stationNo} için uyumlu harici yükler`}
      resource="compatibility"
      error={errors.message}
      submitting={saving || munitions === null}
      onSubmit={save}
      onClose={onClose}
    >
      {munitions === null && !errors.message && <Loading />}
      {munitions?.length === 0 && <p className="text-muted">Önce harici yük tanımlayın.</p>}
      <ul className="space-y-1">
        {munitions?.map((m) => (
          <li key={m.id}>
            <label className="flex min-h-10 cursor-pointer items-center gap-3 rounded-control border border-line px-3 hover:bg-inset has-checked:border-action/60">
              <input
                type="checkbox"
                data-testid={`compatibility-munition-${m.id}`}
                checked={checked.has(m.id)}
                onChange={() => toggle(m.id)}
                className="size-4 accent-action"
              />
              <span className="flex-1">{m.name}</span>
              <span className="text-small text-muted">{MUNITION_CATEGORY_LABELS[m.category]}</span>
              <span className="num w-20 text-right text-muted">{formatExact(m.weightLb)} lb</span>
            </label>
          </li>
        ))}
      </ul>
    </FormModal>
  )
}
