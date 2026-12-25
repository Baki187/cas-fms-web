import { createContext, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'

const DetailsContext = createContext<string[]>([])
const SetDetailsContext = createContext<(details: string[]) => void>(() => undefined)

const SEPARATOR = '\n'

/** Üst çubuktaki sayfa konumunun, menü öğesinden sonraki bölümleri (ör. görev adı ve sekme). */
export function BreadcrumbProvider({ children }: { children: ReactNode }) {
  const [details, setDetails] = useState<string[]>([])
  return (
    <SetDetailsContext value={setDetails}>
      <DetailsContext value={details}>{children}</DetailsContext>
    </SetDetailsContext>
  )
}

export function useBreadcrumbDetails(): string[] {
  return useContext(DetailsContext)
}

/** Sayfanın konum ayrıntısını bildirir; henüz yüklenmemiş bölüm undefined verilir. Sayfadan çıkınca silinir. */
export function useBreadcrumb(...details: (string | undefined)[]) {
  const setDetails = useContext(SetDetailsContext)
  const key = details.filter(Boolean).join(SEPARATOR)
  useEffect(() => {
    setDetails(key ? key.split(SEPARATOR) : [])
    return () => setDetails([])
  }, [key, setDetails])
}
