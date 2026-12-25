import { formatNm } from '../utils/format'

interface Ring {
  id: number
  name: string
  radiusNm: number
}

const SIZE = 360
const CENTER = SIZE / 2
const MAX_R = SIZE / 2 - 14
const LABEL_GAP = 19

/** Bölge yarıçaplarını aynı ölçekte iç içe halkalarla karşılaştırır. Yalnızca görseldir; değerler tablodadır. */
export default function RadiusRings({ rings }: { rings: Ring[] }) {
  const largestFirst = [...rings].sort((a, b) => b.radiusNm - a.radiusNm)
  const max = largestFirst[0]?.radiusNm ?? 0
  if (max <= 0) return null

  // Etiket halkanın üstüne yazılır; komşu halkanın etiketiyle çakışıyorsa altına, orası da doluysa hiç (adı tabloda yazar)
  let lastTop = Infinity
  let lastBottom = Infinity
  const placed = largestFirst.map((ring) => {
    const r = (ring.radiusNm / max) * MAX_R
    let labelY: number | null = null
    if (r > 34 && lastTop - r >= LABEL_GAP) {
      labelY = CENTER - r + 17
      lastTop = r
    } else if (r > 34 && lastBottom - r >= LABEL_GAP) {
      labelY = CENTER + r - 8
      lastBottom = r
    }
    return { ring, r, labelY }
  })

  return (
    <svg viewBox={`0 0 ${SIZE} ${SIZE}`} aria-hidden className="mx-auto block w-full max-w-sm">
      {placed.map(({ ring, r }) => (
        <circle key={ring.id} cx={CENTER} cy={CENTER} r={r} className="fill-danger/10 stroke-danger" strokeWidth={1.25} />
      ))}
      {/* Etiketler tüm halkalardan sonra çizilir; koyu kontur, altından geçen çizgiyi keser */}
      {placed.map(
        ({ ring, labelY }) =>
          labelY !== null && (
            <text
              key={ring.id}
              x={CENTER}
              y={labelY}
              textAnchor="middle"
              strokeWidth={5}
              className="num fill-fg stroke-panel text-small font-semibold [paint-order:stroke]"
            >
              {ring.name} {formatNm(ring.radiusNm)}
            </text>
          ),
      )}
      <circle cx={CENTER} cy={CENTER} r={2.5} className="fill-fg" />
    </svg>
  )
}
