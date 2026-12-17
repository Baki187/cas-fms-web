import { useEffect, useMemo, useRef, useState } from 'react'
import { plannerApi } from '../../../api/missions'
import ConfirmDialog from '../../../components/ConfirmDialog'
import Panel from '../../../components/mission/Panel'
import LazyMissionMap from '../../../components/map/LazyMissionMap'
import { routeProps } from '../../../components/map/types'
import type { MapBase } from '../../../components/map/types'
import { btnDanger, btnPrimary, btnSecondary, inputBase } from '../../../components/ui'
import { useDraft } from '../../../hooks/useDraft'
import { WAYPOINT_TYPE_LABELS } from '../../../types/mission'
import type { Calculation, MissionDetail, WaypointType } from '../../../types/mission'
import type { Catalog, EditTabProps } from './types'

/** Geri Al geçmişinin derinliği (REQ-MSN-07: en az 20 adım). */
const UNDO_LIMIT = 50
const WAYPOINT_TYPES: WaypointType[] = ['BASE', 'IP', 'TARGET']

interface WaypointDraft {
  type: WaypointType
  lat: string
  lon: string
}
interface ZoneDraft {
  threatTypeId: string
  lat: string
  lon: string
}
interface RouteDraft {
  waypoints: WaypointDraft[]
  zones: ZoneDraft[]
}

function toDraft(mission: MissionDetail): RouteDraft {
  return {
    waypoints: mission.waypoints.map((w) => ({ type: w.type, lat: String(w.latitude), lon: String(w.longitude) })),
    zones: mission.threatSites.map((s) => ({
      threatTypeId: String(s.threatTypeId),
      lat: String(s.latitude),
      lon: String(s.longitude),
    })),
  }
}

/** Boş → null, sayı değil → NaN (backend 400 verir; istemci uyarısı da gösterilir). */
function parseCoord(value: string): number | null {
  const trimmed = value.trim().replace(',', '.')
  return trimmed === '' ? null : Number(trimmed)
}

/** Harita için: boş veya sayı olmayan girdi → null (çizilmez). */
function finite(value: string): number | null {
  const n = parseCoord(value)
  return n == null || Number.isNaN(n) ? null : n
}

function coordProblem(label: string, value: string, limit: number, name: string): string | null {
  const n = parseCoord(value)
  if (n == null) return `${label}: ${name} boş`
  if (Number.isNaN(n) || n < -limit || n > limit) return `${label}: ${name} −${limit} ile ${limit} arasında olmalıdır`
  return null
}

/** İstemci tarafı kontrol (REQ-MSN-05/06). Mesajlar backend kurallarıyla aynı sırada; son sözü backend söyler. */
function routeWarnings(draft: RouteDraft): string[] {
  const warnings: string[] = []
  const types = draft.waypoints.map((w) => w.type)
  if (types.length < 2) warnings.push('Rota en az 2 noktadan oluşmalıdır')
  if (types.length > 0 && types[0] !== 'BASE') warnings.push('İlk rota noktası Üs olmalıdır')
  if (types.length > 0 && types[types.length - 1] !== 'BASE') warnings.push('Son rota noktası Üs olmalıdır')
  if (!types.includes('TARGET')) warnings.push('Rotada en az bir Görev Noktası bulunmalıdır')
  draft.waypoints.forEach((w, i) => {
    for (const problem of [
      coordProblem(`${i + 1}. nokta`, w.lat, 90, 'enlem'),
      coordProblem(`${i + 1}. nokta`, w.lon, 180, 'boylam'),
    ]) {
      if (problem) warnings.push(problem)
    }
  })
  draft.zones.forEach((z, i) => {
    if (z.threatTypeId === '') warnings.push(`${i + 1}. bölge: tip seçilmedi`)
    for (const problem of [
      coordProblem(`${i + 1}. bölge`, z.lat, 90, 'enlem'),
      coordProblem(`${i + 1}. bölge`, z.lon, 180, 'boylam'),
    ]) {
      if (problem) warnings.push(problem)
    }
  })
  return warnings
}

type MapMode = 'pan' | 'waypoint' | 'zone'
const MAP_MODES: { key: MapMode; label: string }[] = [
  { key: 'pan', label: 'Gezin' },
  { key: 'waypoint', label: 'Nokta Ekle' },
  { key: 'zone', label: 'Bölge Ekle' },
]

/** Rota noktaları (REQ-MSN-05), kısıtlı bölgeler (REQ-MSN-06), Geri Al / Temizle (REQ-MSN-07). */
export default function RouteTab({
  mission,
  catalog,
  readOnly,
  onSaved,
  onDirtyChange,
  onError,
  clearError,
  latest,
  active,
}: EditTabProps & { catalog: Catalog; latest: Calculation | null; active: boolean }) {
  const baseline = useMemo(() => toDraft(mission), [mission])
  const { draft, setDraft, dirty, resetOnNextBaseline } = useDraft(baseline)
  const [history, setHistory] = useState<RouteDraft[]>([])
  // Aynı alana art arda yazmak tek geri alma adımıdır
  const lastEditKey = useRef<string | null>(null)
  const [confirmClear, setConfirmClear] = useState(false)
  const [saving, setSaving] = useState(false)
  const [mode, setMode] = useState<MapMode>('pan')
  const [newType, setNewType] = useState<WaypointType>('TARGET')
  const [newZoneType, setNewZoneType] = useState(() => String(catalog.threatTypes[0]?.id ?? ''))
  // Harita sekme ilk açıldığında kurulur: gizli (boyutsuz) kapsayıcıda Leaflet yanlış yakınlaşır
  const [mapOpened, setMapOpened] = useState(active)
  if (active && !mapOpened) setMapOpened(true)

  useEffect(() => onDirtyChange(dirty), [dirty, onDirtyChange])

  /** Taslağı değiştirir ve önceki hâli geri alma geçmişine ekler. */
  function change(next: RouteDraft, editKey: string | null = null) {
    if (editKey === null || editKey !== lastEditKey.current) {
      setHistory((prev) => [...prev, draft].slice(-UNDO_LIMIT))
    }
    lastEditKey.current = editKey
    setDraft(next)
  }

  function undo() {
    if (history.length === 0) return
    lastEditKey.current = null
    setDraft(history[history.length - 1])
    setHistory((prev) => prev.slice(0, -1))
  }

  const setWaypoint = (index: number, patch: Partial<WaypointDraft>, editKey: string | null = null) =>
    change({ ...draft, waypoints: draft.waypoints.map((w, i) => (i === index ? { ...w, ...patch } : w)) }, editKey)

  const setZone = (index: number, patch: Partial<ZoneDraft>, editKey: string | null = null) =>
    change({ ...draft, zones: draft.zones.map((z, i) => (i === index ? { ...z, ...patch } : z)) }, editKey)

  function moveWaypoint(index: number, delta: number) {
    const target = index + delta
    if (target < 0 || target >= draft.waypoints.length) return
    const next = [...draft.waypoints]
    ;[next[index], next[target]] = [next[target], next[index]]
    change({ ...draft, waypoints: next })
  }

  function addBase(baseId: string) {
    const airBase = catalog.airBases.find((b) => String(b.id) === baseId)
    if (!airBase) return
    change({
      ...draft,
      waypoints: [...draft.waypoints, { type: 'BASE', lat: String(airBase.latitude), lon: String(airBase.longitude) }],
    })
  }

  const warnings = routeWarnings(draft)

  async function save() {
    setSaving(true)
    clearError()
    try {
      let updated: MissionDetail | null = null
      if (JSON.stringify(draft.waypoints) !== JSON.stringify(baseline.waypoints)) {
        updated = await plannerApi.replaceWaypoints(
          mission.id,
          draft.waypoints.map((w) => ({ type: w.type, latitude: parseCoord(w.lat), longitude: parseCoord(w.lon) })),
        )
      }
      if (JSON.stringify(draft.zones) !== JSON.stringify(baseline.zones)) {
        updated = await plannerApi.replaceThreatSites(
          mission.id,
          draft.zones.map((z) => ({
            threatTypeId: z.threatTypeId === '' ? null : Number(z.threatTypeId),
            latitude: parseCoord(z.lat),
            longitude: parseCoord(z.lon),
          })),
        )
      }
      if (updated) {
        resetOnNextBaseline()
        onSaved(updated, 'Rota ve kısıtlı bölgeler kaydedildi')
      }
    } catch (e) {
      onError(e)
      // Rota kaydedilip bölgeler reddedildiyse görev yine de güncellenmiştir → yeniden yüklenir
      plannerApi.get(mission.id).then((fresh) => onSaved(fresh, ''), () => undefined)
    } finally {
      setSaving(false)
    }
  }

  const coordClass = `${inputBase} border-line py-1 font-mono`

  const addWaypoint = (type: WaypointType, lat: number, lon: number) =>
    change({ ...draft, waypoints: [...draft.waypoints, { type, lat: String(lat), lon: String(lon) }] })
  const removeWaypoint = (index: number) => change({ ...draft, waypoints: draft.waypoints.filter((_, j) => j !== index) })
  const removeZone = (index: number) => change({ ...draft, zones: draft.zones.filter((_, j) => j !== index) })

  // Harita tablo ile aynı taslağı okur ve aynı change() üzerinden yazar (Geri Al kapsar)
  const mapWaypoints = draft.waypoints.map((w) => ({ type: w.type, lat: finite(w.lat), lon: finite(w.lon) }))
  const mapZones = draft.zones.map((z) => {
    const type = catalog.threatTypes.find((t) => String(t.id) === z.threatTypeId)
    return { lat: finite(z.lat), lon: finite(z.lon), name: type?.name ?? null, radiusNm: type?.engagementRadiusNm ?? null }
  })
  const editing = readOnly
    ? undefined
    : {
        mode,
        onMapClick: (lat: number, lon: number) => {
          if (mode === 'waypoint') addWaypoint(newType, lat, lon)
          else change({ ...draft, zones: [...draft.zones, { threatTypeId: newZoneType, lat: String(lat), lon: String(lon) }] })
        },
        onBaseClick: (base: MapBase) => addWaypoint('BASE', base.latitude, base.longitude),
        onMoveWaypoint: (i: number, lat: number, lon: number) => setWaypoint(i, { lat: String(lat), lon: String(lon) }),
        onMoveZone: (i: number, lat: number, lon: number) => setZone(i, { lat: String(lat), lon: String(lon) }),
        onDeleteWaypoint: removeWaypoint,
        onDeleteZone: removeZone,
      }

  return (
    <div className="grid gap-4 xl:grid-cols-2">
      <div className="min-w-0 space-y-4">
        <Panel title="Rota Noktaları">
          <fieldset disabled={readOnly}>
            <div className="mb-3 flex flex-wrap items-center gap-2">
              <button
                type="button"
                data-testid="waypoint-add-button"
                onClick={() => change({ ...draft, waypoints: [...draft.waypoints, { type: 'TARGET', lat: '', lon: '' }] })}
                className={btnPrimary}
              >
                + Nokta ekle
              </button>
              <select
                data-testid="waypoint-add-base"
                aria-label="Üs ekle"
                value=""
                onChange={(e) => addBase(e.target.value)}
                className={`${inputBase} w-auto border-line py-1 text-xs`}
              >
                <option value="">+ Üs ekle…</option>
                {catalog.airBases.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name} ({b.icaoCode})
                  </option>
                ))}
              </select>
              <span className="flex-1" />
              <button
                type="button"
                data-testid="waypoint-undo"
                disabled={history.length === 0}
                onClick={undo}
                title={`${history.length} adım geri alınabilir`}
                className={btnSecondary}
              >
                Geri Al
              </button>
              <button
                type="button"
                data-testid="waypoint-clear"
                disabled={draft.waypoints.length === 0}
                onClick={() => setConfirmClear(true)}
                className={btnDanger}
              >
                Temizle
              </button>
            </div>

            <div className="overflow-x-auto border border-line">
              <table data-testid="waypoint-table" className="w-full border-collapse text-sm">
                <thead>
                  <tr className="border-b border-line bg-bg text-left text-xs uppercase tracking-wider text-muted">
                    <th className="px-2 py-2 font-normal">Sıra</th>
                    <th className="px-2 py-2 font-normal">Tip</th>
                    <th className="px-2 py-2 font-normal">Enlem (°)</th>
                    <th className="px-2 py-2 font-normal">Boylam (°)</th>
                    <th className="px-2 py-2 text-right font-normal">İşlemler</th>
                  </tr>
                </thead>
                <tbody>
                  {draft.waypoints.length === 0 && (
                    <tr>
                      <td data-testid="waypoint-empty" colSpan={5} className="px-3 py-6 text-center text-muted">
                        Rota noktası yok. Üs ekleyerek başlayın.
                      </td>
                    </tr>
                  )}
                  {draft.waypoints.map((w, i) => {
                    const seq = i + 1
                    return (
                      <tr key={i} data-testid={`waypoint-row-${seq}`} className="border-b border-line last:border-b-0">
                        <td className="px-2 py-1 font-mono">{seq}</td>
                        <td className="px-2 py-1">
                          <select
                            data-testid={`waypoint-type-${seq}`}
                            aria-label={`${seq}. nokta tipi`}
                            value={w.type}
                            onChange={(e) => setWaypoint(i, { type: e.target.value as WaypointType })}
                            className={`${inputBase} border-line py-1`}
                          >
                            {WAYPOINT_TYPES.map((t) => (
                              <option key={t} value={t}>
                                {WAYPOINT_TYPE_LABELS[t]}
                              </option>
                            ))}
                          </select>
                        </td>
                        <td className="px-2 py-1">
                          <input
                            data-testid={`waypoint-lat-${seq}`}
                            aria-label={`${seq}. nokta enlem`}
                            inputMode="decimal"
                            value={w.lat}
                            onChange={(e) => setWaypoint(i, { lat: e.target.value }, `wp-${i}-lat`)}
                            className={coordClass}
                          />
                        </td>
                        <td className="px-2 py-1">
                          <input
                            data-testid={`waypoint-lon-${seq}`}
                            aria-label={`${seq}. nokta boylam`}
                            inputMode="decimal"
                            value={w.lon}
                            onChange={(e) => setWaypoint(i, { lon: e.target.value }, `wp-${i}-lon`)}
                            className={coordClass}
                          />
                        </td>
                        <td className="px-2 py-1">
                          <div className="flex justify-end gap-1">
                            <button type="button" data-testid={`waypoint-up-${seq}`} aria-label="Yukarı taşı" disabled={i === 0} onClick={() => moveWaypoint(i, -1)} className={btnSecondary}>
                              ▲
                            </button>
                            <button type="button" data-testid={`waypoint-down-${seq}`} aria-label="Aşağı taşı" disabled={i === draft.waypoints.length - 1} onClick={() => moveWaypoint(i, 1)} className={btnSecondary}>
                              ▼
                            </button>
                            <button
                              type="button"
                              data-testid={`waypoint-delete-${seq}`}
                              onClick={() => removeWaypoint(i)}
                              className={btnDanger}
                            >
                              Sil
                            </button>
                          </div>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          </fieldset>
        </Panel>

        <Panel title="Kısıtlı Bölgeler">
          <fieldset disabled={readOnly}>
            <div className="mb-3">
              <button
                type="button"
                data-testid="zone-add-button"
                onClick={() => change({ ...draft, zones: [...draft.zones, { threatTypeId: '', lat: '', lon: '' }] })}
                className={btnPrimary}
              >
                + Bölge ekle
              </button>
            </div>
            <div className="overflow-x-auto border border-line">
              <table data-testid="zone-table" className="w-full border-collapse text-sm">
                <thead>
                  <tr className="border-b border-line bg-bg text-left text-xs uppercase tracking-wider text-muted">
                    <th className="px-2 py-2 font-normal">#</th>
                    <th className="px-2 py-2 font-normal">Tip (yarıçap)</th>
                    <th className="px-2 py-2 font-normal">Merkez enlem (°)</th>
                    <th className="px-2 py-2 font-normal">Merkez boylam (°)</th>
                    <th className="px-2 py-2 text-right font-normal">İşlemler</th>
                  </tr>
                </thead>
                <tbody>
                  {draft.zones.length === 0 && (
                    <tr>
                      <td data-testid="zone-empty" colSpan={5} className="px-3 py-6 text-center text-muted">
                        Kısıtlı bölge yok
                      </td>
                    </tr>
                  )}
                  {draft.zones.map((z, i) => {
                    const n = i + 1
                    return (
                      <tr key={i} data-testid={`zone-row-${n}`} className="border-b border-line last:border-b-0">
                        <td className="px-2 py-1 font-mono">{n}</td>
                        <td className="px-2 py-1">
                          <select
                            data-testid={`zone-type-${n}`}
                            aria-label={`${n}. bölge tipi`}
                            value={z.threatTypeId}
                            onChange={(e) => setZone(i, { threatTypeId: e.target.value })}
                            className={`${inputBase} border-line py-1`}
                          >
                            <option value="">Seçiniz</option>
                            {catalog.threatTypes.map((t) => (
                              <option key={t.id} value={t.id}>
                                {t.name} ({t.engagementRadiusNm} NM)
                              </option>
                            ))}
                          </select>
                        </td>
                        <td className="px-2 py-1">
                          <input
                            data-testid={`zone-lat-${n}`}
                            aria-label={`${n}. bölge enlem`}
                            inputMode="decimal"
                            value={z.lat}
                            onChange={(e) => setZone(i, { lat: e.target.value }, `zone-${i}-lat`)}
                            className={coordClass}
                          />
                        </td>
                        <td className="px-2 py-1">
                          <input
                            data-testid={`zone-lon-${n}`}
                            aria-label={`${n}. bölge boylam`}
                            inputMode="decimal"
                            value={z.lon}
                            onChange={(e) => setZone(i, { lon: e.target.value }, `zone-${i}-lon`)}
                            className={coordClass}
                          />
                        </td>
                        <td className="px-2 py-1 text-right">
                          <button
                            type="button"
                            data-testid={`zone-delete-${n}`}
                            onClick={() => removeZone(i)}
                            className={btnDanger}
                          >
                            Sil
                          </button>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          </fieldset>
        </Panel>

        <div className="flex items-start justify-between gap-4">
          <ul data-testid="route-warnings" className="space-y-1 text-sm">
            {warnings.map((w) => (
              <li key={w} className="border-l-2 border-warn pl-2 text-warn">
                {w}
              </li>
            ))}
          </ul>
          <button
            type="button"
            data-testid="route-save-button"
            disabled={readOnly || saving || !dirty}
            onClick={save}
            className={`${btnPrimary} shrink-0`}
          >
            {saving ? 'Kaydediliyor…' : 'Kaydet'}
          </button>
        </div>
      </div>

      <div className="min-w-0 space-y-2 self-start xl:sticky xl:top-2">
        <div className="flex flex-wrap items-center gap-2 border border-line bg-panel p-2">
          {MAP_MODES.map((m) => (
            <button
              key={m.key}
              type="button"
              data-testid={`map-mode-${m.key}`}
              aria-pressed={!readOnly && mode === m.key}
              disabled={readOnly && m.key !== 'pan'}
              onClick={() => setMode(m.key)}
              className={(readOnly ? m.key === 'pan' : mode === m.key) ? btnPrimary : btnSecondary}
            >
              {m.label}
            </button>
          ))}
          {!readOnly && mode === 'waypoint' && (
            <select
              data-testid="map-waypoint-type"
              aria-label="Eklenecek nokta tipi"
              value={newType}
              onChange={(e) => setNewType(e.target.value as WaypointType)}
              className={`${inputBase} w-auto border-line py-1 text-xs`}
            >
              {WAYPOINT_TYPES.map((t) => (
                <option key={t} value={t}>
                  {WAYPOINT_TYPE_LABELS[t]}
                </option>
              ))}
            </select>
          )}
          {!readOnly && mode === 'zone' && (
            <select
              data-testid="map-zone-type"
              aria-label="Eklenecek bölge tipi"
              value={newZoneType}
              onChange={(e) => setNewZoneType(e.target.value)}
              className={`${inputBase} w-auto border-line py-1 text-xs`}
            >
              {catalog.threatTypes.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name} ({t.engagementRadiusNm} NM)
                </option>
              ))}
            </select>
          )}
          <span className="flex-1" />
          <button type="button" data-testid="map-undo" disabled={readOnly || history.length === 0} onClick={undo} className={btnSecondary}>
            Geri Al
          </button>
          <button
            type="button"
            data-testid="map-clear"
            disabled={readOnly || draft.waypoints.length === 0}
            onClick={() => setConfirmClear(true)}
            className={btnDanger}
          >
            Temizle
          </button>
        </div>
        {mapOpened && (
          <LazyMissionMap
            testId="mission-map"
            waypoints={mapWaypoints}
            zones={mapZones}
            bases={catalog.airBases}
            editing={editing}
            showCursor
            {...routeProps(latest, mission.updatedAt, dirty)}
          />
        )}
      </div>

      {confirmClear && (
        <ConfirmDialog
          title="Rotayı Temizle"
          message="Tüm rota noktaları silinsin mi? (Kaydetmeden önce Geri Al ile geri alınabilir.)"
          confirmLabel="Temizle"
          onConfirm={() => {
            change({ ...draft, waypoints: [] })
            setConfirmClear(false)
          }}
          onCancel={() => setConfirmClear(false)}
        />
      )}
    </div>
  )
}
