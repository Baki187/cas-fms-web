import { useGLTF } from '@react-three/drei'
import { useEffect, useMemo } from 'react'
import * as THREE from 'three'
import Decals from './Decals'
import type { ModelConfig } from './models'
import { createPaint } from './paint'

/** Uçak gövdesi: glTF + THK boyası + çıkartmalar + (gerekiyorsa) iniş takımı. Uçağın şekline dokunulmaz. */
export default function AircraftModel({ url, config, tailNumber }: { url: string; config: ModelConfig; tailNumber: string }) {
  // Draco kapalı: modeller meshopt ile sıkıştırıldı, dışarıdan (CDN) çözücü indirilmez
  const { scene } = useGLTF(url, false)

  const { model, paintMeshes, materials } = useMemo(() => {
    const model = scene.clone(true)
    const paintMeshes: THREE.Mesh[] = []
    const replaced = new Map<THREE.Material, THREE.MeshStandardMaterial>()
    model.traverse((object) => {
      const mesh = object as THREE.Mesh
      if (!mesh.isMesh) return
      const source = mesh.material as THREE.MeshStandardMaterial
      let material = replaced.get(source)
      if (!material) {
        material = prepareMaterial(source)
        replaced.set(source, material)
      }
      mesh.material = material
      if (source.name === 'paint') paintMeshes.push(mesh)
    })
    model.updateMatrixWorld(true)
    return { model, paintMeshes, materials: [...replaced.values()] }
  }, [scene])

  useEffect(() => () => materials.forEach((m) => m.dispose()), [materials])

  return (
    <group>
      <primitive object={model} />
      <Decals config={config} meshes={paintMeshes} tailNumber={tailNumber} />
      {config.gear.map((wheel) => (
        <Wheel key={`${wheel.x}:${wheel.z}`} {...wheel} />
      ))}
    </group>
  )
}

/** Boya dışındaki parçalar (kanopi, egzoz, iniş takımı, kokpit) gri boyanmaz. */
function prepareMaterial(source: THREE.MeshStandardMaterial): THREE.MeshStandardMaterial {
  if (source.name === 'paint') return createPaint(source)
  const material = source.clone()
  if (/glass/i.test(source.name)) {
    material.color.set('#3a3a34')
    material.metalness = 0.9
    material.roughness = 0.04
    material.transparent = true
    material.opacity = 0.42
    material.depthWrite = false
    material.envMapIntensity = 1.8
  } else if (source.name === 'exhaust') {
    material.color.multiplyScalar(0.45)
    material.metalness = 0.75
    material.roughness = 0.5
  }
  return material
}

function Wheel({ x, z, radius, top }: { x: number; z: number; radius: number; top: number }) {
  const strut = top - radius
  return (
    <group position={[x, 0, z]}>
      <mesh position={[0, radius, 0]} rotation={[Math.PI / 2, 0, 0]}>
        <cylinderGeometry args={[radius, radius, radius * 0.6, 32]} />
        <meshStandardMaterial color="#0d0d0d" roughness={0.9} />
      </mesh>
      <mesh position={[0, radius, 0]} rotation={[Math.PI / 2, 0, 0]}>
        <cylinderGeometry args={[radius * 0.5, radius * 0.5, radius * 0.64, 24]} />
        <meshStandardMaterial color="#8d9194" metalness={0.7} roughness={0.4} />
      </mesh>
      <mesh position={[0, radius + strut / 2, 0]}>
        <cylinderGeometry args={[0.06, 0.08, strut, 16]} />
        <meshStandardMaterial color="#b8bcbf" metalness={0.8} roughness={0.35} />
      </mesh>
    </group>
  )
}
