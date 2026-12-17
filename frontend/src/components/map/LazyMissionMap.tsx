import { Component, lazy, Suspense } from 'react'
import type { ReactNode } from 'react'
import type { MissionMapProps } from './types'

// Leaflet yalnızca harita ilk kez gösterildiğinde indirilir (ayrı paket)
const MissionMap = lazy(() => import('./MissionMap'))

export default function LazyMissionMap(props: MissionMapProps) {
  return (
    <MapErrorBoundary>
      <Suspense fallback={<Notice testId="map-loading">Harita yükleniyor…</Notice>}>
        <MissionMap {...props} />
      </Suspense>
    </MapErrorBoundary>
  )
}

/** Harita paketi indirilemezse sayfanın geri kalanı çalışmaya devam eder. */
class MapErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    return this.state.failed ? <Notice testId="map-error">Harita açılamadı. Bilgiler tabloda.</Notice> : this.props.children
  }
}

function Notice({ testId, children }: { testId: string; children: ReactNode }) {
  return (
    <div data-testid={testId} className="flex h-96 items-center justify-center border border-line bg-bg font-mono text-xs uppercase tracking-widest text-muted">
      {children}
    </div>
  )
}
