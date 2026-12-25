import type { ReactNode } from 'react'
import { useApiData } from '../../hooks/useApiData'
import Page from '../Page'
import Loading from '../ui/Loading'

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
      {loading && !data && <Loading rows={4} />}
      {data && children(data)}
    </Page>
  )
}
