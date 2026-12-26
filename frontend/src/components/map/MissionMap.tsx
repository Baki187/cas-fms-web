import L from 'leaflet'
import type { LeafletEventHandlerFnMap } from 'leaflet'
import { useEffect, useState } from 'react'
import { Maximize } from 'lucide-react'
import { Circle, MapContainer, Marker, Pane, Polyline, TileLayer, Tooltip, useMapEvents } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'
import './map.css'
import type { WaypointType } from '../../types/mission'
import { formatCoord, formatNm } from '../../utils/format'
import { COLORS } from '../../theme'
import Button from '../ui/Button'
import type { MapEditing, MissionMapProps } from './types'

const NM_TO_M = 1852
/** Backend RouteConstants.SAFETY_MARGIN_NM ile aynı. */
const SAFETY_MARGIN_NM = 2
/** Hiç nokta yoksa: Malatya çevresi. */
const DEFAULT_CENTER: [number, number] = [38.4353, 38.0909]
const DEFAULT_ZOOM = 8

const WAYPOINT_CLASS: Record<WaypointType, string> = { BASE: 'wp-base', IP: 'wp-ip', TARGET: 'wp-target' }

const icons = new Map<string, L.DivIcon>()
/** Aynı HTML için aynı ikon nesnesi: her çizimde işaretçi DOM'u yeniden kurulmaz. */
function divIcon(html: string, size: number, shift = 0): L.DivIcon {
  const key = `${shift}|${html}`
  let icon = icons.get(key)
  if (!icon) {
    icon = L.divIcon({ html, className: 'map-icon', iconSize: [size, size], iconAnchor: [size / 2 - shift, size / 2] })
    icons.set(key, icon)
  }
  return icon
}

const escapeHtml = (s: string) => s.replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`)

/** Leaflet çizgiye öznitelik verdirmez; testid, çizgi haritaya eklenince SVG öğesine yazılır. */
const routeLineHandlers = (stale: boolean): LeafletEventHandlerFnMap => ({
  add: (e) => {
    const element = (e.target as L.Polyline).getElement()
    element?.setAttribute('data-testid', 'map-route-line')
    element?.setAttribute('data-stale', String(stale))
  },
})
const CURRENT_ROUTE_LINE = routeLineHandlers(false)
const STALE_ROUTE_LINE = routeLineHandlers(true)

const hasPosition = <T extends { lat: number | null; lon: number | null }>(p: T): p is T & { lat: number; lon: number } =>
  p.lat != null && p.lon != null && Math.abs(p.lat) <= 90 && Math.abs(p.lon) <= 180

/** Haritadan gelen koordinat: ±180'e sarılır, 4 ondalık (imleç göstergesiyle aynı). */
function toCoords(latlng: L.LatLng): [number, number] {
  const { lat, lng } = latlng.wrap()
  return [Number(Math.max(-90, Math.min(90, lat)).toFixed(4)), Number(lng.toFixed(4))]
}

export default function MissionMap({
  testId,
  waypoints,
  zones,
  route,
  routeStale,
  routeError,
  bases = [],
  editing,
  showCursor = false,
  className = 'h-[70vh] min-h-96',
}: MissionMapProps) {
  const [map, setMap] = useState<L.Map | null>(null)
  const [ready, setReady] = useState(false)

  const placedWaypoints = waypoints.map((w, index) => ({ ...w, index })).filter(hasPosition)
  const placedZones = zones.map((z, index) => ({ ...z, index })).filter(hasPosition)

  function fit(target: L.Map) {
    const bounds = L.latLngBounds([])
    placedWaypoints.forEach((w) => bounds.extend([w.lat, w.lon]))
    placedZones.forEach((z) => {
      const radiusM = ((z.radiusNm ?? 0) + (z.radiusNm ? SAFETY_MARGIN_NM : 0)) * NM_TO_M
      bounds.extend(L.latLng(z.lat, z.lon).toBounds(radiusM * 2))
    })
    route.forEach((leg) => leg.path.forEach((p) => bounds.extend([p.lat, p.lon])))
    if (bounds.isValid()) target.fitBounds(bounds, { padding: [40, 40], maxZoom: 10, animate: false })
    else target.setView(DEFAULT_CENTER, DEFAULT_ZOOM, { animate: false })
  }

  // Açılışta bir kez sığdır; kapsayıcı boyutu değişince Leaflet'e bildir (gizli sekmede boyut 0'dır)
  useEffect(() => {
    if (!map) return
    map.attributionControl.setPrefix(false)
    fit(map)
    // Çocuk katmanlar bu efektten önce eklenmiştir. Karolar bilerek beklenmez: dış sunucudan gelirler,
    // gelmeseler de rota, noktalar ve bölgeler çizilidir (Selenium data-ready bekler)
    setReady(true)
    const observer = new ResizeObserver(([entry]) => {
      if (entry.contentRect.width > 0) map.invalidateSize({ animate: false })
    })
    observer.observe(map.getContainer())
    return () => observer.disconnect()
    // fit yalnızca ilk açılışta çalışmalı; sonrası "Sığdır" düğmesiyle
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [map])

  // Çift tık yakınlaştırması ekleme modlarında iki nokta üretirdi
  const adding = editing != null && editing.mode !== 'pan'
  useEffect(() => {
    if (adding) map?.doubleClickZoom.disable()
    else map?.doubleClickZoom.enable()
  }, [map, adding])

  return (
    <div data-testid={testId} data-ready={ready ? 'true' : 'false'} className="overflow-hidden rounded-panel border border-line bg-panel">
      <div className="relative isolate">
        <MapContainer
          ref={setMap}
          center={DEFAULT_CENTER}
          zoom={DEFAULT_ZOOM}
          className={`mission-map w-full ${adding ? 'map-crosshair' : ''} ${className}`}
        >
          <TileLayer
            className="map-tiles"
            url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
            maxZoom={19}
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">OpenStreetMap</a> contributors'
          />
          {editing && <ClickHandler editing={editing} />}

          {placedZones.map((z) => {
            if (z.radiusNm == null) return null
            const label = `${z.name} · ${formatNm(z.radiusNm)}`
            return [
              <Circle
                key={`zone-${z.index}`}
                center={[z.lat, z.lon]}
                radius={z.radiusNm * NM_TO_M}
                pathOptions={{ color: COLORS.danger, weight: 1.5, fillOpacity: 0.2 }}
              >
                <Tooltip sticky>{label}</Tooltip>
              </Circle>,
              <Circle
                key={`margin-${z.index}`}
                center={[z.lat, z.lon]}
                radius={(z.radiusNm + SAFETY_MARGIN_NM) * NM_TO_M}
                interactive={false}
                pathOptions={{ color: COLORS.warn, weight: 1.25, dashArray: '6 6', fill: false }}
              />,
            ]
          })}

          {route.map((leg, i) => (
            <Polyline
              key={`leg-${i}-${routeStale}`}
              positions={leg.path.map((p): [number, number] => [p.lat, p.lon])}
              className={routeStale ? 'map-route map-route-gray' : 'map-route'}
              pathOptions={routeStale ? { color: COLORS.muted, weight: 4, opacity: 0.5 } : { color: COLORS.route, weight: 4, opacity: 0.95 }}
              eventHandlers={routeStale ? STALE_ROUTE_LINE : CURRENT_ROUTE_LINE}
            >
              <Tooltip sticky>{`Bacak ${i + 1} · ${formatNm(leg.lengthNm)}`}</Tooltip>
            </Polyline>
          ))}

          {/* Ayrı katman: rota sonradan gelse de planlanan çizgi üstte kalır */}
          <Pane name="planned" style={{ zIndex: 450 }}>
            <Polyline
              positions={placedWaypoints.map((w): [number, number] => [w.lat, w.lon])}
              interactive={false}
              pathOptions={{ color: '#ffffff', weight: 1.2, dashArray: '7 7', opacity: 0.8 }}
            />
          </Pane>

          {bases.map((base) => (
            <Marker
              key={base.icaoCode}
              position={[base.latitude, base.longitude]}
              icon={divIcon(
                `<div class="base-marker" data-testid="map-base-${escapeHtml(base.icaoCode)}"><span>${escapeHtml(base.icaoCode)}</span></div>`,
                10,
              )}
              title={base.name}
              keyboard={false}
              eventHandlers={editing?.mode === 'waypoint' ? { click: () => editing.onBaseClick(base) } : {}}
            />
          ))}

          {placedZones.map((z) => (
            <Marker
              key={`zone-marker-${z.index}`}
              position={[z.lat, z.lon]}
              icon={divIcon(`<div class="map-marker zone-center" data-testid="map-zone-${z.index + 1}">${z.index + 1}</div>`, 26)}
              zIndexOffset={500}
              draggable={editing != null}
              eventHandlers={markerHandlers(
                editing && ((lat, lon) => editing.onMoveZone(z.index, lat, lon)),
                editing && (() => editing.onDeleteZone(z.index)),
              )}
            >
              <Tooltip>{z.radiusNm == null ? 'Tip seçilmedi' : `${z.name} · ${formatNm(z.radiusNm)}`}</Tooltip>
            </Marker>
          ))}

          {placedWaypoints.map((w) => {
            // Üssün üstündeki nokta üs işaretçisini örter; tıklama üsse iletilir (dönüş noktası eklenebilsin)
            const base = bases.find((b) => b.latitude === w.lat && b.longitude === w.lon)
            // Aynı koordinattaki sonraki noktalar (ör. dönüş üssü) yana kaydırılır: tüm sıra numaraları görünür
            const overlap = placedWaypoints.filter((o) => o.index < w.index && o.lat === w.lat && o.lon === w.lon).length
            return (
              <Marker
                key={`wp-${w.index}`}
                position={[w.lat, w.lon]}
                icon={divIcon(
                  `<div class="map-marker ${WAYPOINT_CLASS[w.type]}" data-testid="map-waypoint-${w.index + 1}">${w.index + 1}</div>`,
                  26,
                  overlap * 22,
                )}
                zIndexOffset={1000}
                draggable={editing != null}
                eventHandlers={{
                  ...markerHandlers(
                    editing && ((lat, lon) => editing.onMoveWaypoint(w.index, lat, lon)),
                    editing && (() => editing.onDeleteWaypoint(w.index)),
                  ),
                  ...(editing?.mode === 'waypoint' && base ? { click: () => editing.onBaseClick(base) } : {}),
                }}
              />
            )
          })}
        </MapContainer>

        <Button
          icon={Maximize}
          data-testid="map-fit"
          onClick={() => map && fit(map)}
          className="absolute top-2 right-2 z-[1000] bg-panel"
        >
          Sığdır
        </Button>
        <div className="pointer-events-none absolute top-2 right-32 left-14 z-[1000] flex flex-col items-start gap-1">
          {routeStale && route.length > 0 && (
            <span data-testid="map-route-stale" className="rounded-panel border border-warn bg-panel px-2.5 py-1 font-medium text-warn">
              Rota değişti, yeniden hesaplayın
            </span>
          )}
          {routeError && (
            <span data-testid="map-route-error" className="rounded-panel border border-danger bg-panel px-2.5 py-1 font-medium text-danger">
              {routeError}
            </span>
          )}
        </div>
        {showCursor && map && <CursorCoords map={map} />}
      </div>
      <Legend />
    </div>
  )
}

/** Çizgi ve alanların anlamı. */
function Legend() {
  const items = [
    { label: 'Hesaplanan rota', swatch: 'border-t-4 border-route' },
    { label: 'Planlanan rota', swatch: 'border-t-2 border-dashed border-white' },
    { label: 'Kısıtlı bölge', swatch: 'h-3 border border-danger bg-danger/25' },
    { label: `Güvenlik payı (+${SAFETY_MARGIN_NM} NM)`, swatch: 'border-t-2 border-dashed border-warn' },
  ]
  return (
    <ul className="flex flex-wrap gap-x-5 gap-y-1 border-t border-line px-3 py-1.5 text-small text-muted">
      {items.map((item) => (
        <li key={item.label} className="flex items-center gap-2">
          <span aria-hidden className={`inline-block w-6 ${item.swatch}`} />
          {item.label}
        </li>
      ))}
    </ul>
  )
}

function markerHandlers(move?: (lat: number, lon: number) => void, remove?: () => void): LeafletEventHandlerFnMap {
  if (!move || !remove) return {}
  return {
    dragend: (e) => move(...toCoords((e.target as L.Marker).getLatLng())),
    contextmenu: remove,
  }
}

function ClickHandler({ editing }: { editing: MapEditing }) {
  useMapEvents({
    click: (e) => {
      if (editing.mode !== 'pan') editing.onMapClick(...toCoords(e.latlng))
    },
  })
  return null
}

/** Ayrı bileşen: fare hareketi tüm haritayı yeniden çizdirmez. */
function CursorCoords({ map }: { map: L.Map }) {
  const [text, setText] = useState('—')
  useEffect(() => {
    const move = (e: L.LeafletMouseEvent) => {
      const [lat, lon] = toCoords(e.latlng)
      setText(`${formatCoord(lat)}, ${formatCoord(lon)}`)
    }
    const out = () => setText('—')
    map.on('mousemove', move).on('mouseout', out)
    return () => {
      map.off('mousemove', move).off('mouseout', out)
    }
  }, [map])
  return (
    <div
      data-testid="map-cursor-coords"
      className="pointer-events-none num absolute bottom-2 left-2 z-[1000] rounded-panel border border-line bg-panel px-2 py-1 text-small text-fg"
    >
      {text}
    </div>
  )
}
