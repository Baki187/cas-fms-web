import { OrbitControls } from '@react-three/drei'
import { useFrame, useThree } from '@react-three/fiber'
import { useEffect, useRef } from 'react'
import type { ComponentRef } from 'react'
import * as THREE from 'three'

export type ViewName = 'front' | 'side' | 'top' | 'free'

const TARGET = new THREE.Vector3(0, 1.9, 0)

/** [azimut (Y ekseni, 0 = sağ kanat tarafı), kutup açısı, mesafe / uçak boyu] */
const VIEWS: Record<ViewName, [number, number, number]> = {
  front: [Math.PI / 2, 1.47, 1.05],
  side: [0, 1.48, 1.2],
  top: [0, 0.001, 1.6],
  free: [0.95, 1.2, 1.25],
}

function viewSpherical(view: ViewName, length: number) {
  const [theta, phi, factor] = VIEWS[view]
  return new THREE.Spherical(factor * length, phi, theta)
}

/** Damping'li yörünge kamerası; hazır açılara yumuşak geçer. Kamera zeminin altına inemez. */
export default function CameraRig({ view, request, length }: { view: ViewName; request: number; length: number }) {
  const controls = useRef<ComponentRef<typeof OrbitControls>>(null)
  const goal = useRef<THREE.Spherical | null>(null)
  const current = useRef(new THREE.Spherical())
  const camera = useThree((s) => s.camera)
  const invalidate = useThree((s) => s.invalidate)

  // İlk açılış: serbest görünüm, animasyonsuz
  useEffect(() => {
    camera.position.setFromSpherical(viewSpherical('free', length)).add(TARGET)
    controls.current?.update()
    invalidate()
  }, [camera, invalidate, length])

  useEffect(() => {
    if (request === 0) return
    current.current.setFromVector3(camera.position.clone().sub(TARGET))
    const next = viewSpherical(view, length)
    // Kısa yoldan dön
    const turn = next.theta - current.current.theta
    next.theta = current.current.theta + Math.atan2(Math.sin(turn), Math.cos(turn))
    goal.current = next
    invalidate()
  }, [view, request, length, camera, invalidate])

  useFrame((_, delta) => {
    const to = goal.current
    if (!to) return
    const t = 1 - Math.exp(-6 * Math.min(delta, 0.05))
    const s = current.current
    s.radius += (to.radius - s.radius) * t
    s.phi += (to.phi - s.phi) * t
    s.theta += (to.theta - s.theta) * t
    camera.position.setFromSpherical(s).add(TARGET)
    controls.current?.update()
    if (Math.abs(to.radius - s.radius) + Math.abs(to.phi - s.phi) + Math.abs(to.theta - s.theta) < 0.002) goal.current = null
    invalidate()
  })

  return (
    <OrbitControls
      ref={controls}
      target={TARGET}
      enableDamping
      dampingFactor={0.08}
      enablePan={false}
      minDistance={length * 0.45}
      maxDistance={length * 2.2}
      minPolarAngle={0}
      maxPolarAngle={Math.PI / 2 - 0.04}
      onStart={() => {
        goal.current = null
      }}
    />
  )
}
