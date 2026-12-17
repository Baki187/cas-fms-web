import { useEffect, useMemo, useRef, useState } from 'react'
import { errorMessage } from '../../../api/client'
import { plannerApi } from '../../../api/missions'
import Panel from '../../../components/mission/Panel'
import LazyHangar from '../../../components/hangar/LazyHangar'
import { toHangarStations } from '../../../components/hangar/stations'
import RatioBar from '../../../components/mission/RatioBar'
import { btnPrimary, inputBase } from '../../../components/ui'
import { useDraft } from '../../../hooks/useDraft'
import type { AircraftTypeDetail, LoadoutPreview } from '../../../types/mission'
import { formatDrag, formatLb, formatLbPerHr } from '../../../utils/format'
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
      <p data-testid="loadout-no-aircraft" className="border border-warn/60 bg-warn/10 px-4 py-3 text-sm text-warn">
        Önce Genel sekmesinden uçak seçin.
      </p>
    )
  }
  if (!typeDetail) {
    return <p className="font-mono text-xs text-muted">YÜKLENİYOR…</p>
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

  /** 3D'de tıklanan istasyon: tablo satırı vurgulanır, seçim kutusu odaklanır. */
  function selectStation(stationNo: number) {
    setSelectedStation(stationNo)
    const select = tableRef.current?.querySelector<HTMLSelectElement>(`[data-testid="loadout-select-${stationNo}"]`)
    select?.focus({ preventScroll: true })
    select?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
  }

  return (
    <div>
      <div className="grid gap-4 xl:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
        <Panel title={`${type.name} — İstasyonlar`}>
          <fieldset disabled={readOnly}>
            <div className="overflow-x-auto border border-line">
              <table ref={tableRef} data-testid="loadout-table" className="w-full border-collapse text-sm">
                <thead>
                  <tr className="border-b border-line bg-bg text-left text-xs uppercase tracking-wider text-muted">
                    <th className="px-3 py-2 font-normal">No</th>
                    <th className="px-3 py-2 text-right font-normal">Azami yük</th>
                    <th className="px-3 py-2 font-normal">Harici yük</th>
                    <th className="px-3 py-2 text-right font-normal">Ağırlık</th>
                    <th className="px-3 py-2 text-right font-normal">Drag index</th>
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
                        className="border-b border-line last:border-b-0 data-[selected=true]:bg-accent/10"
                      >
                        <td className="px-3 py-2 font-mono">{hardpoint.stationNo}</td>
                        <td className="px-3 py-2 text-right font-mono">{formatLb(hardpoint.maxLoadLb)}</td>
                        <td className="px-3 py-2">
                          <select
                            data-testid={`loadout-select-${hardpoint.stationNo}`}
                            aria-label={`İstasyon ${hardpoint.stationNo} yükü`}
                            value={selectedId}
                            onFocus={() => setSelectedStation(hardpoint.stationNo)}
                            onChange={(e) => setDraft((prev) => ({ ...prev, [hardpoint.id]: e.target.value }))}
                            className={`${inputBase} py-1 ${overload ? 'border-danger' : 'border-line'}`}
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
                          className={`px-3 py-2 text-right font-mono ${overload ? 'text-danger' : ''}`}
                        >
                          {selected ? formatLb(selected.weightLb) : '—'}
                        </td>
                        <td data-testid={`loadout-drag-${hardpoint.stationNo}`} className="px-3 py-2 text-right font-mono">
                          {selected ? formatDrag(selected.dragIndex) : '—'}
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          </fieldset>
          <div className="mt-3 flex justify-end">
            <button
              type="button"
              data-testid="loadout-save-button"
              disabled={readOnly || saving || !dirty}
              onClick={save}
              className={btnPrimary}
            >
              {saving ? 'Kaydediliyor…' : 'Kaydet'}
            </button>
          </div>
        </Panel>

        <Panel title="Canlı Gösterge" testId="loadout-gauges">
          {previewError && <p data-testid="gauge-error" className="mb-3 text-xs text-danger">{previewError}</p>}
          <dl className="grid grid-cols-3 gap-3">
            <Gauge label="Drag index" testId="gauge-drag-index" value={formatDrag(preview?.totalDragIndex)} />
            <Gauge label="Brüt ağırlık" testId="gauge-gross-weight" value={formatLb(preview?.grossWeightLb)} />
            <Gauge label="Yakıt akışı" testId="gauge-fuel-flow" value={formatLbPerHr(preview?.fuelFlowLbPerHr)} />
          </dl>
          <div className="mt-4">
            <RatioBar
              testId="gauge-weight-bar"
              label="Brüt ağırlık / MTOW"
              value={preview?.grossWeightLb ?? null}
              max={type.mtowLb}
              caption={`${formatLb(preview?.grossWeightLb)} / ${formatLb(type.mtowLb)}`}
            />
          </div>
          <div className="mt-4">
            <h3 className="mb-1 text-xs uppercase tracking-wider text-muted">Uyarılar</h3>
            <ul data-testid="gauge-warnings" className="space-y-1 text-sm">
              {preview && preview.warnings.length === 0 && <li className="text-muted">Uyarı yok</li>}
              {preview?.warnings.map((w) => (
                <li key={w} className="border-l-2 border-warn pl-2 text-warn">
                  {w}
                </li>
              ))}
            </ul>
          </div>
        </Panel>
      </div>

      {opened && (
        <div className="mt-4">
          <LazyHangar
            modelFile={type.modelFile}
            tailNumber={mission.aircraft.tailNumber}
            stations={stations}
            selectedStation={selectedStation}
            onSelectStation={readOnly ? undefined : selectStation}
          />
        </div>
      )}
    </div>
  )
}

function Gauge({ label, testId, value }: { label: string; testId: string; value: string }) {
  return (
    <div className="border border-line bg-bg px-3 py-2">
      <dt className="text-xs uppercase tracking-wider text-muted">{label}</dt>
      <dd data-testid={testId} className="font-mono text-lg font-bold text-accent">
        {value}
      </dd>
    </div>
  )
}
