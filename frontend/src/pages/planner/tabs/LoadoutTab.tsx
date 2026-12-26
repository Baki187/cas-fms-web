import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { errorMessage } from '../../../api/client'
import { plannerApi } from '../../../api/missions'
import LazyHangar from '../../../components/hangar/LazyHangar'
import { toHangarStations } from '../../../components/hangar/stations'
import RatioBar from '../../../components/mission/RatioBar'
import Button from '../../../components/ui/Button'
import Loading from '../../../components/ui/Loading'
import Notice from '../../../components/ui/Notice'
import Panel from '../../../components/ui/Panel'
import Readout from '../../../components/ui/Readout'
import { selectClass, thClass } from '../../../components/ui/styles'
import { useDraft } from '../../../hooks/useDraft'
import type { AircraftTypeDetail, LoadoutPreview } from '../../../types/mission'
import { formatDrag, formatInteger, formatLb, formatLbPerHr } from '../../../utils/format'
import type { EditTabProps } from './types'

const PREVIEW_DELAY_MS = 300

/** Yükleme (REQ-MSN-03) + canlı gösterge (REQ-MSN-04). Taslak: hardpointId → munitionId ("" = boş). */
export default function LoadoutTab({
  mission,
  typeDetail,
  active,
  readOnly,
  onSaved,
  onDirtyChange,
  onError,
  clearError,
}: EditTabProps & { typeDetail: AircraftTypeDetail | null; active: boolean }) {
  const baseline = useMemo(() => {
    const map: Record<string, string> = {}
    for (const station of typeDetail?.hardpoints ?? []) map[station.hardpoint.id] = ''
    for (const item of mission.loadouts) map[item.hardpointId] = String(item.munitionId)
    return map
  }, [mission.loadouts, typeDetail])
  const { draft, setDraft, dirty, resetOnNextBaseline } = useDraft(baseline)
  const [saving, setSaving] = useState(false)
  const [preview, setPreview] = useState<LoadoutPreview | null>(null)
  const [previewError, setPreviewError] = useState<string | null>(null)
  const requestSeq = useRef(0)
  const [selectedStation, setSelectedStation] = useState<number | null>(null)
  // Hangar (three.js) sekme ilk kez açılınca yüklenir, sonra bağlı kalır
  const [opened, setOpened] = useState(active)
  if (active && !opened) setOpened(true)
  const tableRef = useRef<HTMLTableElement>(null)
  const stations = useMemo(() => (typeDetail ? toHangarStations(typeDetail, draft) : []), [typeDetail, draft])

  useEffect(() => onDirtyChange(dirty), [dirty, onDirtyChange])

  /** 3D'de tıklanan istasyon: tablo satırı vurgulanır, seçim kutusu odaklanır. Sabit referans: sahne boşuna çizilmesin. */
  const selectStation = useCallback((stationNo: number) => {
    setSelectedStation(stationNo)
    const select = tableRef.current?.querySelector<HTMLSelectElement>(`[data-testid="loadout-select-${stationNo}"]`)
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    select?.focus({ preventScroll: true })
    select?.scrollIntoView({ block: 'nearest', behavior: reducedMotion ? 'auto' : 'smooth' })
  }, [])

  const items = useMemo(
    () =>
      Object.entries(draft)
        .filter(([, munitionId]) => munitionId !== '')
        .map(([hardpointId, munitionId]) => ({ hardpointId: Number(hardpointId), munitionId: Number(munitionId) })),
    [draft],
  )
  const itemsKey = JSON.stringify(items)
  const typeId = typeDetail?.aircraftType.id ?? null

  // Her seçim değişikliğinde 300 ms sonra önizleme; eski yanıtlar sıra numarasıyla elenir
  useEffect(() => {
    if (typeId == null) return
    const seq = ++requestSeq.current
    const timer = window.setTimeout(() => {
      plannerApi
        .previewLoadout(typeId, JSON.parse(itemsKey))
        .then((result) => {
          if (seq !== requestSeq.current) return
          setPreview(result)
          setPreviewError(null)
        })
        .catch((e) => {
          if (seq === requestSeq.current) setPreviewError(errorMessage(e))
        })
    }, PREVIEW_DELAY_MS)
    return () => window.clearTimeout(timer)
  }, [typeId, itemsKey])

  if (!mission.aircraft) {
    return (
      <Notice tone="warn" testId="loadout-no-aircraft">
        Önce Genel sekmesinden uçak seçin.
      </Notice>
    )
  }
  if (!typeDetail) {
    return <Loading />
  }

  async function save() {
    setSaving(true)
    clearError()
    try {
      const updated = await plannerApi.replaceLoadout(mission.id, items)
      resetOnNextBaseline()
      onSaved(updated, 'Yükleme kaydedildi')
    } catch (e) {
      onError(e)
    } finally {
      setSaving(false)
    }
  }

  const type = typeDetail.aircraftType

  return (
    <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      <Panel title={`${type.name} istasyonları`} flush>
        <fieldset disabled={readOnly}>
          <div className="overflow-x-auto">
            <table ref={tableRef} data-testid="loadout-table" className="w-full border-collapse">
              <thead>
                <tr className="bg-inset">
                  <th className={thClass}>No</th>
                  <th className={thClass}>Harici yük</th>
                  <th className={`${thClass} text-right`}>Ağırlık (lb)</th>
                  <th className={`${thClass} text-right`}>Azami (lb)</th>
                  <th className={`${thClass} text-right`}>Drag index</th>
                </tr>
              </thead>
              <tbody>
                {typeDetail.hardpoints.length === 0 && (
                  <tr>
                    <td colSpan={5} className="px-3 py-6 text-center text-muted">
                      Bu uçak tipinde istasyon tanımlı değil
                    </td>
                  </tr>
                )}
                {typeDetail.hardpoints.map(({ hardpoint, compatibleMunitions }) => {
                  const selectedId = draft[hardpoint.id] ?? ''
                  const selected = compatibleMunitions.find((m) => String(m.id) === selectedId)
                  const overload = selected != null && selected.weightLb > hardpoint.maxLoadLb
                  return (
                    <tr
                      key={hardpoint.id}
                      data-testid={`loadout-station-${hardpoint.stationNo}`}
                      data-selected={selectedStation === hardpoint.stationNo}
                      className="border-t border-line data-[selected=true]:bg-action/10 data-[selected=true]:[&>td:first-child]:shadow-[inset_3px_0_0_var(--color-action)]"
                    >
                      <td className="num px-3 py-1 font-semibold">{hardpoint.stationNo}</td>
                      <td className="w-full min-w-36 px-3 py-1">
                        <select
                          data-testid={`loadout-select-${hardpoint.stationNo}`}
                          aria-label={`İstasyon ${hardpoint.stationNo} yükü`}
                          aria-invalid={overload || undefined}
                          value={selectedId}
                          onFocus={() => setSelectedStation(hardpoint.stationNo)}
                          onChange={(e) => setDraft((prev) => ({ ...prev, [hardpoint.id]: e.target.value }))}
                          className={`${selectClass} w-full`}
                        >
                          <option value="">Boş</option>
                          {compatibleMunitions.map((m) => (
                            <option key={m.id} value={m.id}>
                              {m.name}
                            </option>
                          ))}
                        </select>
                      </td>
                      <td
                        data-testid={`loadout-weight-${hardpoint.stationNo}`}
                        className={`num px-3 py-1 text-right ${overload ? 'font-semibold text-danger' : ''}`}
                      >
                        {formatInteger(selected?.weightLb)}
                      </td>
                      <td className="num px-3 py-1 text-right text-muted">{formatInteger(hardpoint.maxLoadLb)}</td>
                      <td data-testid={`loadout-drag-${hardpoint.stationNo}`} className="num px-3 py-1 text-right">
                        {formatDrag(selected?.dragIndex)}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </fieldset>
        <div className="flex justify-end border-t border-line px-4 py-3">
          <Button variant="primary" data-testid="loadout-save-button" disabled={readOnly || saving || !dirty} onClick={save}>
            {saving ? 'Kaydediliyor…' : 'Kaydet'}
          </Button>
        </div>
      </Panel>

      <div className="min-w-0 space-y-4">
        <Panel title="Canlı gösterge" testId="loadout-gauges">
          {previewError && (
            <Notice tone="danger" testId="gauge-error" className="mb-3">
              {previewError}
            </Notice>
          )}
          <dl className="mb-3 grid grid-cols-3 gap-2">
            <Readout label="Drag index" testId="gauge-drag-index" value={formatDrag(preview?.totalDragIndex)} tone="text-ok" />
            <Readout label="Brüt ağırlık" testId="gauge-gross-weight" value={formatLb(preview?.grossWeightLb)} tone="text-ok" />
            <Readout label="Yakıt akışı" testId="gauge-fuel-flow" value={formatLbPerHr(preview?.fuelFlowLbPerHr)} tone="text-ok" />
          </dl>
          <RatioBar
            testId="gauge-weight-bar"
            label="Brüt ağırlık / MTOW"
            value={preview?.grossWeightLb ?? null}
            max={type.mtowLb}
            caption={`${formatLb(preview?.grossWeightLb)} / ${formatLb(type.mtowLb)}`}
          />
          <ul data-testid="gauge-warnings" aria-label="Uyarılar" className="mt-3 space-y-2">
            {preview && preview.warnings.length === 0 && <li className="text-small text-muted">Uyarı yok</li>}
            {preview?.warnings.map((w) => (
              <Notice key={w} tone="warn" as="li">
                {w}
              </Notice>
            ))}
          </ul>
        </Panel>

        {opened && (
          <LazyHangar
            modelFile={type.modelFile}
            tailNumber={mission.aircraft.tailNumber}
            stations={stations}
            selectedStation={selectedStation}
            onSelectStation={readOnly ? undefined : selectStation}
          />
        )}
      </div>
    </div>
  )
}
