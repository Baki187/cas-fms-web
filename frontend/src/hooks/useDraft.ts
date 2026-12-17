import { useCallback, useState } from 'react'

interface Draft<T> {
  draft: T
  setDraft: (next: T | ((prev: T) => T)) => void
  /** Taslak, sunucudaki değerden (baseline) farklı mı? → sekme adındaki nokta. */
  dirty: boolean
  /** Bir sonraki baseline değişiminde taslağı ona eşitle (kaydetme sonrası). */
  resetOnNextBaseline: () => void
  /** Taslağı hemen baseline'a döndür. */
  discard: () => void
}

/**
 * Sunucudan gelen değerin (baseline) düzenlenebilir kopyası.
 * Baseline değiştiğinde (ör. başka bir sekme kaydetti ve görev yeniden yüklendi) taslak kirli değilse
 * yeni değere güncellenir; kirliyse kullanıcının değişiklikleri korunur.
 * Karşılaştırma JSON ile yapılır; bu yüzden T düz veri olmalıdır.
 */
export function useDraft<T>(baseline: T): Draft<T> {
  const baselineKey = JSON.stringify(baseline)
  const [draft, setDraftState] = useState<T>(baseline)
  const [knownKey, setKnownKey] = useState(baselineKey)
  const [pendingReset, setPendingReset] = useState(false)

  // Render sırasında türetilmiş durum güncellemesi (React'in önerdiği "önceki prop'u sakla" kalıbı)
  if (knownKey !== baselineKey) {
    setKnownKey(baselineKey)
    if (pendingReset || JSON.stringify(draft) === knownKey) {
      setDraftState(baseline)
    }
    setPendingReset(false)
  }

  const setDraft = useCallback((next: T | ((prev: T) => T)) => setDraftState(next), [])
  const resetOnNextBaseline = useCallback(() => setPendingReset(true), [])
  const discard = useCallback(() => setDraftState(JSON.parse(baselineKey) as T), [baselineKey])

  return { draft, setDraft, dirty: JSON.stringify(draft) !== baselineKey, resetOnNextBaseline, discard }
}
