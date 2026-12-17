import type { AircraftTypeDetail } from '../../types/mission'
import type { HangarStation } from './types'

/** Uçak tipinin istasyonlarını seçili yüklerle eşleştirir. selected: hardpointId → munitionId. */
export function toHangarStations(typeDetail: AircraftTypeDetail, selected: Record<string, string | number>): HangarStation[] {
  return typeDetail.hardpoints.map(({ hardpoint, compatibleMunitions }) => {
    const munition = compatibleMunitions.find((m) => String(m.id) === String(selected[hardpoint.id] ?? ''))
    return {
      stationNo: hardpoint.stationNo,
      position: [hardpoint.posX, hardpoint.posY, hardpoint.posZ],
      load: munition ? { category: munition.category, weightLb: munition.weightLb } : null,
    }
  })
}
