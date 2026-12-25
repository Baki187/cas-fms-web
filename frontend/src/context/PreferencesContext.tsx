import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import { loadPreferences, savePreferences } from '../utils/preferences'
import type { Preferences } from '../utils/preferences'

interface PreferencesState {
  preferences: Preferences
  /** Ayarı hemen uygular ve saklar; saklanamazsa false döner (ayar oturum boyunca yine geçerlidir). */
  update: (patch: Partial<Preferences>) => boolean
}

const PreferencesContext = createContext<PreferencesState | null>(null)

/** Kullanıcı bazlı arayüz ayarları. Tablo yoğunluğu CSS ile uygulanır (index.css, `row-cell`). */
export function PreferencesProvider({ userId, children }: { userId: number; children: ReactNode }) {
  const [preferences, setPreferences] = useState(() => loadPreferences(userId))

  function update(patch: Partial<Preferences>): boolean {
    const next = { ...preferences, ...patch }
    setPreferences(next)
    return savePreferences(userId, next)
  }

  return (
    <PreferencesContext value={{ preferences, update }}>
      <div data-density={preferences.tableDensity} className="contents">
        {children}
      </div>
    </PreferencesContext>
  )
}

export function usePreferences(): PreferencesState {
  const context = useContext(PreferencesContext)
  if (!context) {
    throw new Error('usePreferences, PreferencesProvider içinde kullanılmalı')
  }
  return context
}
