import * as THREE from 'three'

/** THK gri şeması (yaklaşık FS değerleri). */
const TOP = new THREE.Color('#4d5359') // FS 36118
const SIDE = new THREE.Color('#84888b') // FS 36270
const BOTTOM = new THREE.Color('#a5a8ab') // FS 36375

/**
 * Gövde boyası: baseColor dokusu yerine yüzeyin dünya normaline göre üç ton karıştırılır.
 * Panel çizgisi detayı modelde normal haritası varsa oradan gelir; yoksa (F-4E) çok hafif çizgiler üretilir.
 */
export function createPaint(source: THREE.MeshStandardMaterial): THREE.MeshStandardMaterial {
  const material = new THREE.MeshStandardMaterial({
    name: 'paint',
    normalMap: source.normalMap,
    normalScale: source.normalScale.clone(),
    roughness: 0.56,
    metalness: 0.2,
    side: THREE.DoubleSide,
  })
  const panelLines = source.normalMap == null
  material.customProgramCacheKey = () => `thk-paint-${panelLines}`
  material.onBeforeCompile = (shader) => {
    Object.assign(shader.uniforms, { uTop: { value: TOP }, uSide: { value: SIDE }, uBottom: { value: BOTTOM } })
    shader.vertexShader = shader.vertexShader
      .replace('#include <common>', '#include <common>\nvarying vec3 vPaintNormal;\nvarying vec3 vPaintPos;')
      .replace(
        '#include <project_vertex>',
        `#include <project_vertex>
        vPaintNormal = normalize(mat3(modelMatrix) * objectNormal);
        vPaintPos = (modelMatrix * vec4(transformed, 1.0)).xyz;`,
      )
    shader.fragmentShader = shader.fragmentShader
      .replace(
        '#include <common>',
        `#include <common>
        uniform vec3 uTop; uniform vec3 uSide; uniform vec3 uBottom;
        varying vec3 vPaintNormal; varying vec3 vPaintPos;
        float paintLine(float v, float spacing) {
          float d = abs(fract(v / spacing + 0.5) - 0.5) * spacing;
          return 1.0 - smoothstep(0.0, fwidth(v) * 1.2 + 0.004, d);
        }`,
      )
      .replace(
        '#include <color_fragment>',
        `#include <color_fragment>
        float up = normalize(vPaintNormal).y;
        vec3 paint = mix(uSide, uTop, smoothstep(0.35, 0.8, up));
        paint = mix(paint, uBottom, smoothstep(0.25, 0.7, -up));
        ${panelLines ? 'paint *= 1.0 - 0.1 * max(paintLine(vPaintPos.x, 1.15), paintLine(vPaintPos.z, 1.05));' : ''}
        diffuseColor.rgb = paint;`,
      )
  }
  return material
}
