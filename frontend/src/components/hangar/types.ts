import type { MunitionCategory } from '../../types/admin'

/** Sahnedeki bir istasyon: askı noktası (metre) ve takılı harici yük. */
export interface HangarStation {
  stationNo: number
  position: [number, number, number]
  load: { category: MunitionCategory; weightLb: number } | null
}

export interface HangarProps {
  /** AircraftType.modelFile (ör. "f16.glb"). */
  modelFile: string | null
  tailNumber: string
  stations: HangarStation[]
  selectedStation?: number | null
  /** Verilmezse sahne salt-okunurdur (tıklama değişiklik yapmaz). */
  onSelectStation?: (stationNo: number) => void
}
