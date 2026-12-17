/**
 * Model başına sahne ayarları. Koordinatlar metre: +X burun, +Y yukarı, +Z sağ kanat.
 * Değerler public/models/*.glb geometrisinden ölçülmüştür.
 */
export interface DecalSpec {
  position: [number, number, number]
  /** Yüzeyden dışarı bakan yön. */
  normal: [number, number, number]
  /** Görselin "yukarı" yönü. */
  up: [number, number, number]
  size: [number, number]
}

export interface ModelConfig {
  /** Uçak uzunluğu (kamera mesafeleri için). */
  length: number
  roundels: DecalSpec[]
  flags: DecalSpec[]
  tailNumbers: DecalSpec[]
  /** Modelde iniş takımı yoksa kodda üretilen tekerlekler. */
  gear: { x: number; z: number; radius: number; top: number }[]
}

/** Üst ve alt kanat yüzeyleri, iki yanda. */
function wingRoundels(x: number, z: number, topY: number, bottomY: number, size: number): DecalSpec[] {
  return [-z, z].flatMap((side): DecalSpec[] => [
    { position: [x, topY, side], normal: [0, 1, 0], up: [1, 0, 0], size: [size, size] },
    { position: [x, bottomY, side], normal: [0, -1, 0], up: [1, 0, 0], size: [size, size] },
  ])
}

/** Dikey kuyruğun iki yüzü. */
function bothFinSides(x: number, y: number, size: [number, number]): DecalSpec[] {
  return [1, -1].map((side): DecalSpec => ({ position: [x, y, side * 0.05], normal: [0, 0, side], up: [0, 1, 0], size }))
}

export const MODELS: Record<string, ModelConfig> = {
  'f16.glb': {
    length: 15,
    roundels: wingRoundels(-2.5, 2.7, 2.0, 1.92, 0.7),
    flags: bothFinSides(-5.9, 4.25, [0.66, 0.44]),
    tailNumbers: bothFinSides(-5.75, 3.72, [1.3, 0.33]),
    gear: [],
  },
  'f4e.glb': {
    length: 19.2,
    roundels: wingRoundels(-1.6, 3.0, 1.81, 1.66, 0.95),
    flags: bothFinSides(-7.9, 4.55, [0.78, 0.52]),
    tailNumbers: bothFinSides(-7.5, 3.9, [1.7, 0.43]),
    gear: [
      { x: 4.2, z: 0, radius: 0.3, top: 1.65 },
      { x: -1.3, z: -2.85, radius: 0.42, top: 1.68 },
      { x: -1.3, z: 2.85, radius: 0.42, top: 1.68 },
    ],
  },
}
