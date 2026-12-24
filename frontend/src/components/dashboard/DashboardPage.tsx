import type { ReactNode } from 'react'
import { useApiData } from '../../hooks/useApiData'
import Page from '../Page'

interface DashboardPageProps<T> {
  /** Bileşen dışında sabit bir işlev olmalıdır (bkz. useApiData). */
  loader: () => Promise<T>
  children: (data: T) => ReactNode
}

/** Dört panonun ortak iskeleti: başlık, yükleniyor, hata (REQ-DASH-01). */
export default function DashboardPage<T>({ loader, children }: DashboardPageProps<T>) {
  const { data, loading, error } = useApiData(loader)
  return (
    <Page title="Pano" error={error}>
      {loading && !data && <p className="font-mono text-xs tracking-wider text-muted">YÜKLENİYOR…</p>}
      {data && children(data)}
    </Page>
  )
}
