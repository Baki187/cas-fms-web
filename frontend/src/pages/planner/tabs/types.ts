import type { AirBase, Aircraft, ThreatType } from '../../../types/admin'
import type { MissionDetail, Pilot } from '../../../types/mission'

/** Katalog verileri: çalışma alanı açılırken bir kez yüklenir. */
export interface Catalog {
  aircraft: Aircraft[]
  pilots: Pilot[]
  airBases: AirBase[]
  threatTypes: ThreatType[]
}

/** Düzenleme sekmelerinin ortak prop'ları. */
export interface EditTabProps {
  mission: MissionDetail
  readOnly: boolean
  /** Kaydetme sonrası güncel görev. */
  onSaved: (mission: MissionDetail, toast: string) => void
  onDirtyChange: (dirty: boolean) => void
  /** Sayfanın üstündeki error-banner. */
  onError: (error: unknown) => void
  clearError: () => void
}
