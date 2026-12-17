import { useTexture } from '@react-three/drei'
import { useEffect, useMemo } from 'react'
import * as THREE from 'three'
import { DecalGeometry } from 'three/examples/jsm/geometries/DecalGeometry.js'
import type { DecalSpec, ModelConfig } from './models'

/** THK kokartı, kuyrukta bayrak ve uçağın kuyruk numarası. */
export default function Decals({ config, meshes, tailNumber }: { config: ModelConfig; meshes: THREE.Mesh[]; tailNumber: string }) {
  const [roundel, flag] = useTexture(['/decals/roundel.svg', '/decals/flag-tr.svg'], (textures) => {
    for (const texture of textures) {
      texture.colorSpace = THREE.SRGBColorSpace
      texture.anisotropy = 8
    }
  })

  // Uçak değişince numara yeniden çizilir
  const number = useMemo(() => tailNumberTexture(tailNumber), [tailNumber])
  useEffect(() => () => number.dispose(), [number])

  return (
    <group>
      {config.roundels.map((spec, i) => (
        <Decal key={`r${i}`} spec={spec} meshes={meshes} map={roundel} />
      ))}
      {config.flags.map((spec, i) => (
        <Decal key={`f${i}`} spec={spec} meshes={meshes} map={flag} />
      ))}
      {config.tailNumbers.map((spec, i) => (
        <Decal key={`n${i}`} spec={spec} meshes={meshes} map={number} />
      ))}
    </group>
  )
}

function Decal({ spec, meshes, map }: { spec: DecalSpec; meshes: THREE.Mesh[]; map: THREE.Texture }) {
  const geometries = useMemo(() => project(spec, meshes), [spec, meshes])
  useEffect(() => () => geometries.forEach((g) => g.dispose()), [geometries])

  return (
    <>
      {geometries.map((geometry, i) => (
        <mesh key={i} geometry={geometry} renderOrder={1}>
          <meshStandardMaterial map={map} transparent roughness={0.55} metalness={0.1} polygonOffset polygonOffsetFactor={-4} depthWrite={false} />
        </mesh>
      ))}
    </>
  )
}

/**
 * Çıkartmayı yüzeye yansıtır. DecalGeometry kutunun içindeki her yüzeyi alır; ince kuyrukta arka yüz de
 * yakalandığı için yalnızca istenen yöne bakan üçgenler tutulur (yoksa yazı arkada ters görünür).
 */
function project(spec: DecalSpec, meshes: THREE.Mesh[]): THREE.BufferGeometry[] {
  const position = new THREE.Vector3(...spec.position)
  const normal = new THREE.Vector3(...spec.normal)
  const look = new THREE.Matrix4().lookAt(normal, new THREE.Vector3(), new THREE.Vector3(...spec.up))
  const orientation = new THREE.Euler().setFromRotationMatrix(look)
  const size = new THREE.Vector3(spec.size[0], spec.size[1], 0.5)

  return meshes.flatMap((mesh) => {
    const decal = new DecalGeometry(mesh, position, orientation, size)
    const positions = decal.getAttribute('position')
    const normals = decal.getAttribute('normal')
    const uvs = decal.getAttribute('uv')
    const kept: number[] = []
    const sum = new THREE.Vector3()
    const n = new THREE.Vector3()
    for (let i = 0; i < (positions?.count ?? 0); i += 3) {
      sum.set(0, 0, 0)
      for (let k = 0; k < 3; k++) sum.add(n.fromBufferAttribute(normals, i + k))
      if (sum.normalize().dot(normal) > 0.35) kept.push(i, i + 1, i + 2)
    }
    if (kept.length === 0) {
      decal.dispose()
      return []
    }
    const geometry = new THREE.BufferGeometry()
    geometry.setAttribute('position', new THREE.Float32BufferAttribute(kept.flatMap((i) => [positions.getX(i), positions.getY(i), positions.getZ(i)]), 3))
    geometry.setAttribute('normal', new THREE.Float32BufferAttribute(kept.flatMap((i) => [normals.getX(i), normals.getY(i), normals.getZ(i)]), 3))
    geometry.setAttribute('uv', new THREE.Float32BufferAttribute(kept.flatMap((i) => [uvs.getX(i), uvs.getY(i)]), 2))
    decal.dispose()
    return [geometry]
  })
}

function tailNumberTexture(text: string): THREE.CanvasTexture {
  const canvas = document.createElement('canvas')
  canvas.width = 512
  canvas.height = 128
  const context = canvas.getContext('2d')!
  context.fillStyle = '#0c0c0c'
  context.font = 'bold 96px Arial, sans-serif'
  context.textAlign = 'center'
  context.textBaseline = 'middle'
  context.fillText(text, 256, 68, 500)
  const texture = new THREE.CanvasTexture(canvas)
  texture.colorSpace = THREE.SRGBColorSpace
  texture.anisotropy = 8
  return texture
}
