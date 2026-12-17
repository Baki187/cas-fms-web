import type { RouteLeg, WaypointType } from '../../types/mission'
import { isNotAfter } from '../../utils/format'

/** Koordinatı eksik / geçersiz satır haritada çizilmez ama sıra numarasını korur. */
export interface MapWaypoint {
  type: WaypointType
  lat: number | null
  lon: number | null
}

export interface MapZone {
  lat: number | null
  lon: number | null
  /** Tip henüz seçilmediyse null: yalnızca merkez işaretçisi çizilir. */
  name: string | null
  radiusNm: number | null
}

export interface MapBase {
  icaoCode: string
  name: string
  latitude: number
  longitude: number
}

/** Düzenleme işlemleri. Verilmezse harita salt-okunurdur. */
export interface MapEditing {
  mode: 'pan' | 'waypoint' | 'zone'
  onMapClick: (lat: number, lon: number) => void
  onBaseClick: (base: MapBase) => void
  onMoveWaypoint: (index: number, lat: number, lon: number) => void
  onMoveZone: (index: number, lat: number, lon: number) => void
  onDeleteWaypoint: (index: number) => void
  onDeleteZone: (index: number) => void
}

export interface MissionMapProps {
  testId: string
  waypoints: MapWaypoint[]
  zones: MapZone[]
  /** Son hesabın rotası; rota bulunamadıysa boş. */
  route: RouteLeg[]
  routeStale: boolean
  /** Rota bulunamadıysa hesap mesajı. */
  routeError: string | null
  bases?: MapBase[]
  editing?: MapEditing
  showCursor?: boolean
  className?: string
}

/** Son hesaptan çizilecek rota bilgisi; planlamacı ve pilot aynı kuralı kullanır. */
export function routeProps(
  calc: { calculatedAt: string; route: RouteLeg[]; routeFailure: { code: string; message: string } } | null,
  missionUpdatedAt: string,
  unsaved: boolean,
): Pick<MissionMapProps, 'route' | 'routeStale' | 'routeError'> {
  if (!calc) return { route: [], routeStale: false, routeError: null }
  const failed = calc.routeFailure.code !== 'NONE'
  return {
    route: failed ? [] : calc.route,
    routeStale: unsaved || !isNotAfter(missionUpdatedAt, calc.calculatedAt),
    routeError: failed ? calc.routeFailure.message : null,
  }
}
