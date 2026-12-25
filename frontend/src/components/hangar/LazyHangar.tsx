import { Component, lazy, Suspense } from 'react'
import type { ReactNode } from 'react'
import type { HangarProps } from './types'

// three.js yalnızca hangar ilk kez gösterildiğinde indirilir (ayrı paket)
const Hangar = lazy(() => import('./Hangar'))

export default function LazyHangar(props: HangarProps) {
  return (
    <HangarErrorBoundary key={props.modelFile}>
      <Suspense fallback={<Notice testId="hangar-loading">3D hangar yükleniyor…</Notice>}>
        <Hangar {...props} />
      </Suspense>
    </HangarErrorBoundary>
  )
}

/** WebGL yoksa veya model indirilemezse sayfanın geri kalanı çalışmaya devam eder. */
class HangarErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    return this.state.failed ? <Notice testId="hangar-error">3D görünüm açılamadı. İstasyon bilgileri tabloda.</Notice> : this.props.children
  }
}

function Notice({ testId, children }: { testId: string; children: ReactNode }) {
  return (
    <div data-testid={testId} className="flex h-[clamp(20rem,calc(100vh-31rem),40rem)] items-center justify-center rounded-panel border border-line bg-panel text-muted">
      {children}
    </div>
  )
}
