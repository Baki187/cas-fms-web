import { ContactShadows, Environment, useProgress } from '@react-three/drei'
import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { EffectComposer, N8AO, SMAA, ToneMapping } from '@react-three/postprocessing'
import { ToneMappingMode } from 'postprocessing'
import { memo, Suspense, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import * as THREE from 'three'
import AircraftModel from './AircraftModel'
import CameraRig from './CameraRig'
import type { ViewName } from './CameraRig'
import { MODELS } from './models'
import Stores from './Stores'
import type { HangarProps } from './types'
import { COLORS } from '../../theme'

const BACKGROUND = COLORS.bg
const VIEW_BUTTONS: { view: ViewName; label: string }[] = [
  { view: 'front', label: 'Ön' },
  { view: 'side', label: 'Yan' },
  { view: 'top', label: 'Üst' },
  { view: 'free', label: 'Serbest' },
]

/**
 * 3D hangar. Yalnızca görseldir: aynı bilgi yanındaki tabloda metin olarak bulunur.
 * memo: üst bileşen sahneyle ilgisiz bir nedenle (kaydetme durumu, gösterge yanıtı) yenilenince sahne yeniden çizilmez.
 */
export default memo(Hangar)

function Hangar({ modelFile, tailNumber, stations, selectedStation = null, onSelectStation }: HangarProps) {
  const [params] = useSearchParams()
  const debug = params.get('debug') === '1'
  const [ready, setReady] = useState(false)
  const [view, setView] = useState<ViewName>('free')
  const [request, setRequest] = useState(0)
  const config = modelFile ? MODELS[modelFile] : undefined

  // Gölge yalnızca uçak veya yükleme değişince yeniden hesaplanır
  const shadowKey = useMemo(() => JSON.stringify([tailNumber, stations.map((s) => [s.stationNo, s.load])]), [tailNumber, stations])

  if (!config) {
    return (
      <p data-testid="hangar-no-model" className="rounded-panel border border-line bg-panel px-4 py-6 text-center text-muted">
        Bu uçak tipi için 3D model tanımlı değil.
      </p>
    )
  }

  return (
    <div className="overflow-hidden rounded-panel border border-line bg-panel">
      <div className="flex flex-wrap items-center gap-1 border-b border-line px-2 py-1.5">
        {VIEW_BUTTONS.map((b) => (
          <button
            key={b.view}
            type="button"
            data-testid={`hangar-view-${b.view}`}
            aria-pressed={view === b.view}
            onClick={() => {
              setView(b.view)
              setRequest((n) => n + 1)
            }}
            className={`h-8 rounded-control border px-3 font-display font-semibold ${view === b.view ? 'border-action bg-action/15 text-action' : 'border-transparent text-muted hover:bg-inset hover:text-fg'}`}
          >
            {b.label}
          </button>
        ))}
        <span className="num ml-auto pr-2 font-semibold text-muted">{tailNumber}</span>
      </div>

      <div data-testid="hangar-canvas" data-ready={ready} className="relative h-[clamp(20rem,calc(100vh-31rem),40rem)]">
        <Canvas
          frameloop="demand"
          dpr={[1, 2]}
          camera={{ fov: 32, near: 0.5, far: 300 }}
          gl={{ antialias: false, powerPreference: 'high-performance' }}
          // Ton eşleme son işlem zincirinde (ACES Filmic) yapılır; çıkış sRGB
          onCreated={({ gl }) => {
            gl.outputColorSpace = THREE.SRGBColorSpace
          }}
        >
          <color attach="background" args={[BACKGROUND]} />
          <fog attach="fog" args={[BACKGROUND, 45, 110]} />
          <Suspense fallback={null}>
            <Environment files="/hdri/small_hangar_01_1k.hdr" environmentIntensity={0.75} />
            <directionalLight position={[12, 18, 8]} intensity={1.6} />
            <directionalLight position={[-14, 8, -10]} intensity={0.5} color="#bcd0ff" />
            <AircraftModel url={`/models/${modelFile}`} config={config} tailNumber={tailNumber} />
            <Stores stations={stations} selectedStation={selectedStation} onSelectStation={onSelectStation} debug={debug} />
            <ContactShadows key={shadowKey} frames={1} position={[0, 0.005, 0]} scale={34} far={7} resolution={1024} blur={3.2} opacity={0.65} />
            <Floor />
            <EffectComposer multisampling={0}>
              <N8AO aoRadius={0.8} distanceFalloff={0.6} intensity={1.6} quality="medium" />
              <ToneMapping mode={ToneMappingMode.ACES_FILMIC} />
              <SMAA />
            </EffectComposer>
            <ReadySignal onReady={setReady} />
          </Suspense>
          <CameraRig view={view} request={request} length={config.length} />
        </Canvas>
        {!ready && <Loading />}
      </div>
    </div>
  )
}

function Loading() {
  const { progress } = useProgress()
  return (
    <div data-testid="hangar-loading" className="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-bg">
      <span className="num text-muted">Model yükleniyor… %{Math.round(progress)}</span>
      <div className="h-1 w-56 bg-inset">
        <div className="h-full bg-action" style={{ width: `${progress}%` }} />
      </div>
    </div>
  )
}

/** Tüm varlıklar yüklenip birkaç kare çizildikten sonra "hazır" der (Selenium data-ready bekler). */
function ReadySignal({ onReady }: { onReady: (ready: boolean) => void }) {
  const invalidate = useThree((s) => s.invalidate)
  const frames = useRef(0)
  useEffect(() => {
    frames.current = 0
    invalidate()
    return () => onReady(false)
  }, [invalidate, onReady])
  useFrame(() => {
    if (frames.current > 3) return
    if (++frames.current > 3) onReady(true)
    else invalidate()
  })
  return null
}

/** Koyu beton zemin: dokusu kodda üretilir, sis ile arka plana karışır. */
function Floor() {
  const texture = useMemo(() => concreteTexture(), [])
  useEffect(() => () => texture.dispose(), [texture])
  return (
    <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.01, 0]}>
      <circleGeometry args={[120, 64]} />
      <meshStandardMaterial map={texture} color="#6a6d6c" roughness={0.82} metalness={0} envMapIntensity={0.45} />
    </mesh>
  )
}

function concreteTexture(): THREE.CanvasTexture {
  const size = 512
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = size
  const context = canvas.getContext('2d')!
  context.fillStyle = '#4a4c4b'
  context.fillRect(0, 0, size, size)
  // Sabit tohumlu gürültü: her açılışta aynı zemin
  let seed = 7
  const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647
  for (let i = 0; i < 26000; i++) {
    const tone = 55 + random() * 45
    context.fillStyle = `rgba(${tone},${tone},${tone},0.35)`
    context.fillRect(random() * size, random() * size, 1 + random() * 2, 1 + random() * 2)
  }
  // Döşeme derzi
  context.strokeStyle = 'rgba(20,20,20,0.55)'
  context.lineWidth = 2
  context.strokeRect(0, 0, size, size)
  const texture = new THREE.CanvasTexture(canvas)
  texture.colorSpace = THREE.SRGBColorSpace
  texture.wrapS = texture.wrapT = THREE.RepeatWrapping
  texture.repeat.set(40, 40) // 240 m çap / 40 = 6 m döşeme
  texture.anisotropy = 8
  return texture
}
