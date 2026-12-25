import { useEffect, useMemo, useRef, useState } from 'react'
import { ChevronDown, ChevronUp, CircleDashed, Eraser, Hand, MapPin, Plus, Trash2, Undo2 } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { plannerApi } from '../../../api/missions'
import ConfirmDialog from '../../../components/ConfirmDialog'
import LazyMissionMap from '../../../components/map/LazyMissionMap'
import { routeProps } from '../../../components/map/types'
import type { MapBase } from '../../../components/map/types'
import ActionBar from '../../../components/ui/ActionBar'
import Button, { IconButton } from '../../../components/ui/Button'
import Notice from '../../../components/ui/Notice'
import Panel from '../../../components/ui/Panel'
import { inputClass, selectClass, thClass } from '../../../components/ui/styles'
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
const MAP_MODES: { key: MapMode; label: string; icon: LucideIcon }[] = [
  { key: 'pan', label: 'Gezin', icon: Hand },
  { key: 'waypoint', label: 'Nokta ekle', icon: MapPin },
  { key: 'zone', label: 'Bölge ekle', icon: CircleDashed },
]

/** Satır içi ikon butonları: pasifken kutu çizilmez. */
const rowIcon = 'w-8 disabled:border-transparent disabled:bg-transparent disabled:opacity-50'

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

  const coordClass = `${inputClass} num w-full min-w-22 px-2!`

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

  const saveButton = (
    <Button variant="primary" size="lg" data-testid="route-save-button" disabled={readOnly || saving || !dirty} onClick={save}>
      {saving ? 'Kaydediliyor…' : 'Kaydet'}
    </Button>
  )

  return (
    <div>
      <div className="grid gap-4 xl:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
        <div className="min-w-0 space-y-4">
          <ul data-testid="route-warnings" className="space-y-2 empty:hidden">
            {warnings.map((w) => (
              <Notice key={w} tone="warn" as="li">
                {w}
              </Notice>
            ))}
          </ul>

          <fieldset disabled={readOnly} className="min-w-0">
            <Panel
              title="Rota noktaları"
              flush
              actions={
                <>
                  <IconButton
                    icon={Undo2}
                    label="Geri al"
                    title={`Geri al (${history.length} adım)`}
                    data-testid="waypoint-undo"
                    disabled={history.length === 0}
                    onClick={undo}
                  />
                  <IconButton
                    icon={Eraser}
                    label="Tüm noktaları temizle"
                    variant="danger"
                    data-testid="waypoint-clear"
                    disabled={draft.waypoints.length === 0}
                    onClick={() => setConfirmClear(true)}
                  />
                </>
              }
            >
              <div className="overflow-x-auto">
                <table data-testid="waypoint-table" className="w-full border-collapse">
                  <thead>
                    <tr className="bg-inset">
                      <th className={thClass}>Sıra</th>
                      <th className={thClass}>Tip</th>
                      <th className={thClass}>Enlem (°)</th>
                      <th className={thClass}>Boylam (°)</th>
                      <th className={`${thClass} text-right`}>İşlemler</th>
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
                        <tr key={i} data-testid={`waypoint-row-${seq}`} className="border-t border-line">
                          <td className="num py-1 pl-3 font-semibold">{seq}</td>
                          <td className="py-1 pl-2">
                            <select
                              data-testid={`waypoint-type-${seq}`}
                              aria-label={`${seq}. nokta tipi`}
                              value={w.type}
                              onChange={(e) => setWaypoint(i, { type: e.target.value as WaypointType })}
                              className={`${selectClass} w-full min-w-36`}
                            >
                              {WAYPOINT_TYPES.map((t) => (
                                <option key={t} value={t}>
                                  {WAYPOINT_TYPE_LABELS[t]}
                                </option>
                              ))}
                            </select>
                          </td>
                          <td className="py-1 pl-2">
                            <input
                              data-testid={`waypoint-lat-${seq}`}
                              aria-label={`${seq}. nokta enlem`}
                              inputMode="decimal"
                              value={w.lat}
                              onChange={(e) => setWaypoint(i, { lat: e.target.value }, `wp-${i}-lat`)}
                              className={coordClass}
                            />
                          </td>
                          <td className="py-1 pl-2">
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
                            <div className="flex justify-end">
                              <IconButton
                                icon={ChevronUp}
                                label="Yukarı taşı"
                                variant="quiet"
                                data-testid={`waypoint-up-${seq}`}
                                disabled={i === 0}
                                onClick={() => moveWaypoint(i, -1)}
                                className={rowIcon}
                              />
                              <IconButton
                                icon={ChevronDown}
                                label="Aşağı taşı"
                                variant="quiet"
                                data-testid={`waypoint-down-${seq}`}
                                disabled={i === draft.waypoints.length - 1}
                                onClick={() => moveWaypoint(i, 1)}
                                className={rowIcon}
                              />
                              <IconButton
                                icon={Trash2}
                                label="Noktayı sil"
                                variant="quiet"
                                data-testid={`waypoint-delete-${seq}`}
                                onClick={() => removeWaypoint(i)}
                                className={`${rowIcon} text-danger!`}
                              />
                            </div>
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
              <div className="flex flex-wrap items-center gap-2 border-t border-line px-4 py-2">
                <Button
                  icon={Plus}
                  data-testid="waypoint-add-button"
                  onClick={() => change({ ...draft, waypoints: [...draft.waypoints, { type: 'TARGET', lat: '', lon: '' }] })}
                >
                  Nokta ekle
                </Button>
                <select
                  data-testid="waypoint-add-base"
                  aria-label="Üs ekle"
                  value=""
                  onChange={(e) => addBase(e.target.value)}
                  className={`${selectClass} w-40`}
                >
                  <option value="">Üs ekle…</option>
                  {catalog.airBases.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name} ({b.icaoCode})
                    </option>
                  ))}
                </select>
              </div>
            </Panel>
          </fieldset>

          <fieldset disabled={readOnly} className="min-w-0">
            <Panel title="Kısıtlı bölgeler" flush>
              <div className="overflow-x-auto">
                <table data-testid="zone-table" className="w-full border-collapse">
                  <thead>
                    <tr className="bg-inset">
                      <th className={thClass}>No</th>
                      <th className={thClass}>Tip (yarıçap)</th>
                      <th className={thClass}>Enlem (°)</th>
                      <th className={thClass}>Boylam (°)</th>
                      <th className={thClass}>
                        <span className="sr-only">İşlemler</span>
                      </th>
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
                        <tr key={i} data-testid={`zone-row-${n}`} className="border-t border-line">
                          <td className="num py-1 pl-3 font-semibold">{n}</td>
                          <td className="py-1 pl-2">
                            <select
                              data-testid={`zone-type-${n}`}
                              aria-label={`${n}. bölge tipi`}
                              value={z.threatTypeId}
                              onChange={(e) => setZone(i, { threatTypeId: e.target.value })}
                              className={`${selectClass} w-full min-w-36`}
                            >
                              <option value="">Seçiniz</option>
                              {catalog.threatTypes.map((t) => (
                                <option key={t.id} value={t.id}>
                                  {t.name} ({t.engagementRadiusNm} NM)
                                </option>
                              ))}
                            </select>
                          </td>
                          <td className="py-1 pl-2">
                            <input
                              data-testid={`zone-lat-${n}`}
                              aria-label={`${n}. bölge enlem`}
                              inputMode="decimal"
                              value={z.lat}
                              onChange={(e) => setZone(i, { lat: e.target.value }, `zone-${i}-lat`)}
                              className={coordClass}
                            />
                          </td>
                          <td className="py-1 pl-2">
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
                            <IconButton
                              icon={Trash2}
                              label="Bölgeyi sil"
                              variant="quiet"
                              data-testid={`zone-delete-${n}`}
                              onClick={() => removeZone(i)}
                              className={`${rowIcon} text-danger!`}
                            />
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
              <div className="border-t border-line px-4 py-2">
                <Button
                  icon={Plus}
                  data-testid="zone-add-button"
                  onClick={() => change({ ...draft, zones: [...draft.zones, { threatTypeId: '', lat: '', lon: '' }] })}
                >
                  Bölge ekle
                </Button>
              </div>
            </Panel>
          </fieldset>
        </div>

        <div className="min-w-0 space-y-2 self-start xl:sticky xl:top-17">
          <div className="flex min-h-13 flex-wrap items-center gap-2 rounded-panel border border-line bg-panel px-2 py-1.5">
            {MAP_MODES.map((m) => {
              const pressed = readOnly ? m.key === 'pan' : mode === m.key
              return (
                <Button
                  key={m.key}
                  icon={m.icon}
                  data-testid={`map-mode-${m.key}`}
                  aria-pressed={!readOnly && mode === m.key}
                  disabled={readOnly && m.key !== 'pan'}
                  onClick={() => setMode(m.key)}
                  className={pressed ? 'border-action! bg-action/15 text-action' : ''}
                >
                  {m.label}
                </Button>
              )
            })}
            {!readOnly && mode === 'waypoint' && (
              <select
                data-testid="map-waypoint-type"
                aria-label="Eklenecek nokta tipi"
                value={newType}
                onChange={(e) => setNewType(e.target.value as WaypointType)}
                className={selectClass}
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
                className={selectClass}
              >
                {catalog.threatTypes.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name} ({t.engagementRadiusNm} NM)
                  </option>
                ))}
              </select>
            )}
            <span className="flex-1" />
            <IconButton icon={Undo2} label="Geri al" data-testid="map-undo" disabled={readOnly || history.length === 0} onClick={undo} />
            <IconButton
              icon={Eraser}
              label="Tüm noktaları temizle"
              variant="danger"
              data-testid="map-clear"
              disabled={readOnly || draft.waypoints.length === 0}
              onClick={() => setConfirmClear(true)}
            />
          </div>
          {mapOpened && (
            <LazyMissionMap
              testId="mission-map"
              waypoints={mapWaypoints}
              zones={mapZones}
              bases={catalog.airBases}
              editing={editing}
              showCursor
              className="h-[60vh] min-h-96"
              {...routeProps(latest, mission.updatedAt, dirty)}
            />
          )}
        </div>
      </div>

      {!readOnly && (
        <ActionBar>
          <div className="flex items-center justify-end gap-4">
            {dirty && <span className="text-warn">Kaydedilmemiş değişiklik var</span>}
            {saveButton}
          </div>
        </ActionBar>
      )}
      {readOnly && <div className="mt-4 flex justify-end">{saveButton}</div>}

      {confirmClear && (
        <ConfirmDialog
          title="Rotayı temizle"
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
