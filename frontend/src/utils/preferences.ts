export type TableDensity = 'comfortable' | 'compact'

/** Kullanıcının bu tarayıcıdaki arayüz ayarları. */
export interface Preferences {
  /** Menü, uygulama açılırken daraltılmış mı gelsin? */
  sidebarCollapsed: boolean
  tableDensity: TableDensity
}

const DEFAULTS: Preferences = { sidebarCollapsed: false, tableDensity: 'comfortable' }

const storageKey = (userId: number) => `cas-fms:preferences:${userId}`

/** Kayıt yoksa, bozuksa veya tarayıcı depolamaya izin vermiyorsa varsayılanlar kullanılır. */
export function loadPreferences(userId: number): Preferences {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey(userId)) ?? '{}') as Partial<Preferences> | null
    return {
      sidebarCollapsed: saved?.sidebarCollapsed === true,
      tableDensity: saved?.tableDensity === 'compact' ? 'compact' : 'comfortable',
    }
  } catch {
    return DEFAULTS
  }
}

/** Kaydedilemezse (gizli pencere, dolu depolama) false döner. */
export function savePreferences(userId: number, preferences: Preferences): boolean {
  try {
    localStorage.setItem(storageKey(userId), JSON.stringify(preferences))
    return true
  } catch {
    return false
  }
}
