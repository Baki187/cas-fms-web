import { Html } from '@react-three/drei'
import type { ThreeEvent } from '@react-three/fiber'
import { useEffect, useMemo } from 'react'
import * as THREE from 'three'
import type { MunitionCategory } from '../../types/admin'
import type { HangarStation } from './types'
import { COLORS } from '../../theme'

/** Askı bloğunun yüksekliği (m). */
const PYLON_HEIGHT = 0.14
/** Fare bu kadar pikselden fazla sürüklendiyse tıklama değil, kamera döndürmedir. */
const CLICK_TOLERANCE_PX = 6

interface Props {
  stations: HangarStation[]
  selectedStation: number | null
  onSelectStation?: (stationNo: number) => void
  debug: boolean
}

/** İstasyonlar: dolu olanda askı + harici yük, boş olanda küçük işaretçi. Tümü kodda üretilen genel geometridir. */
export default function Stores({ stations, selectedStation, onSelectStation, debug }: Props) {
  return (
    <group>
      {stations.map((station) => {
        const selected = station.stationNo === selectedStation
        const click = onSelectStation
          ? (e: ThreeEvent<MouseEvent>) => {
              e.stopPropagation()
              if (e.delta <= CLICK_TOLERANCE_PX) onSelectStation(station.stationNo)
            }
          : undefined
        return (
          <group key={station.stationNo} position={station.position} onClick={click}>
            {station.load ? (
              <Store {...station.load} selected={selected} />
            ) : (
              onSelectStation && (
                <mesh position={[0, -0.09, 0]}>
                  <sphereGeometry args={[selected ? 0.13 : 0.09, 20, 14]} />
                  <meshStandardMaterial
                    color={selected ? COLORS.action : COLORS.muted}
                    emissive={selected ? COLORS.action : COLORS.muted}
                    emissiveIntensity={selected ? 0.9 : 0.25}
                    transparent
                    opacity={0.75}
                  />
                </mesh>
              )
            )}
            {debug && (
              <>
                <mesh renderOrder={10}>
                  <sphereGeometry args={[0.07, 16, 12]} />
                  <meshBasicMaterial color={COLORS.warn} depthTest={false} transparent />
                </mesh>
                <Html center zIndexRange={[20, 0]} style={{ pointerEvents: 'none' }}>
                  <span data-testid={`hangar-debug-${station.stationNo}`} className="rounded-full bg-warn num px-1.5 text-small font-semibold text-bg">
                    {station.stationNo}
                  </span>
                </Html>
              </>
            )}
          </group>
        )
      })}
    </group>
  )
}

/** Ölçüler ağırlıktan türetilir; gerçek ürün şekli değildir. */
function dimensions(category: MunitionCategory, weightLb: number): { length: number; radius: number } {
  switch (category) {
    case 'BOMB': {
      const length = 1.5 + weightLb / 1000
      return { length, radius: length * 0.055 }
    }
    case 'POD':
      return { length: 1.5 + weightLb / 1000, radius: 0.18 }
    case 'COUNTERMEASURE':
      return { length: 0.7, radius: 0.09 }
    default:
      return { length: 2.6, radius: 0.065 }
  }
}

function Store({ category, weightLb, selected }: { category: MunitionCategory; weightLb: number; selected: boolean }) {
  const { length, radius } = dimensions(category, weightLb)
  // Seçili yük camgöbeğine çalar: etkileşimli öğe rengi
  const color = selected ? '#4fb3cc' : '#6f7478'
  return (
    <group>
      <mesh position={[0, -PYLON_HEIGHT / 2, 0]}>
        <boxGeometry args={[Math.min(length * 0.35, 0.7), PYLON_HEIGHT, 0.07]} />
        <meshStandardMaterial color="#62676b" metalness={0.45} roughness={0.5} />
      </mesh>
      <group position={[0, -PYLON_HEIGHT - radius, 0]}>
        {category === 'BOMB' && <Ogive length={length} radius={radius} color={color} />}
        {category !== 'BOMB' && (
          <mesh rotation={[0, 0, category === 'COUNTERMEASURE' ? 0 : Math.PI / 2]}>
            {category === 'POD' && <capsuleGeometry args={[radius, length - radius * 2, 8, 32]} />}
            {category === 'COUNTERMEASURE' && <boxGeometry args={[length, radius * 2, 0.26]} />}
            {category === 'OTHER' && <cylinderGeometry args={[radius, radius, length, 24]} />}
            <meshStandardMaterial color={color} metalness={0.45} roughness={0.42} />
          </mesh>
        )}
      </group>
    </group>
  )
}

/** Sivri burunlu, kuyruğa doğru daralan döner gövde. */
function Ogive({ length, radius, color }: { length: number; radius: number; color: string }) {
  const geometry = useMemo(() => {
    // [boy oranı (0 kuyruk → 1 burun), yarıçap oranı]
    const profile: [number, number][] = [
      [0, 0], [0.001, 0.45], [0.12, 0.62], [0.28, 0.95], [0.42, 1], [0.66, 1],
      [0.76, 0.92], [0.85, 0.72], [0.93, 0.44], [0.98, 0.18], [1, 0],
    ]
    const points = profile.map(([t, r]) => new THREE.Vector2(r * radius, (t - 0.5) * length))
    return new THREE.LatheGeometry(points, 32).rotateZ(-Math.PI / 2) // burun +X
  }, [length, radius])
  useEffect(() => () => geometry.dispose(), [geometry])

  return (
    <mesh geometry={geometry}>
      <meshStandardMaterial color={color} metalness={0.45} roughness={0.42} />
    </mesh>
  )
}
