import { formatLb } from '../../utils/format'
import { LEVEL_BG, LEVEL_TEXT, ratioLevel } from './ratio'

interface FuelStripProps {
  testId: string
  requiredLb: number | null
  bingoLb: number | null
  jokerLb: number | null
  capacityLb: number | null
  /** Hesap eskiyse şerit renksiz çizilir: yeşil, geçerli sonuç demektir. */
  stale?: boolean
}

/**
 * Yakıt şeridi: 0'dan iç yakıt kapasitesine ölçekli çubuk. Gerekli yakıt dolgu, BINGO ve JOKER çentiktir.
 * Gerekli yakıt kapasiteyi aşarsa ölçek ona kadar uzar ve kapasite de çentik olarak görünür.
 */
export default function FuelStrip({ testId, requiredLb, bingoLb, jokerLb, capacityLb, stale = false }: FuelStripProps) {
  const { ratio, level } = ratioLevel(requiredLb, capacityLb)
  const scale = Math.max(capacityLb ?? 0, requiredLb ?? 0)
  const at = (lb: number) => `${(lb / scale) * 100}%`
  const thousands = Array.from({ length: Math.max(0, Math.ceil(scale / 1000) - 1) }, (_, i) => (i + 1) * 1000)
  const over = ratio != null && ratio > 1

  return (
    <div data-testid={testId} data-level={level}>
      <div aria-hidden className="relative h-6 font-display text-small font-semibold text-fg">
        {/* BINGO solda, JOKER sağda: aralarında her zaman 1.000 lb vardır, etiketler çakışmaz */}
        {scale > 0 && bingoLb != null && (
          <span className="absolute pr-1.5" style={{ right: `calc(100% - ${at(bingoLb)})` }}>
            BINGO
          </span>
        )}
        {scale > 0 && jokerLb != null && (
          <span className="absolute pl-1.5" style={{ left: at(jokerLb) }}>
            JOKER
          </span>
        )}
      </div>
      <div aria-hidden className="relative h-5 bg-inset">
        {requiredLb != null && scale > 0 && (
          <div className={`h-full ${stale ? 'bg-control' : LEVEL_BG[level]}`} style={{ width: at(requiredLb) }} />
        )}
        {thousands.map((lb) => (
          <span key={lb} className="absolute bottom-0 h-1.5 w-px bg-bg" style={{ left: at(lb) }} />
        ))}
        {scale > 0 &&
          [bingoLb, jokerLb].map(
            (lb, i) => lb != null && <span key={i} className="absolute -top-2 bottom-0 w-0.5 bg-fg ring-1 ring-bg" style={{ left: at(lb) }} />,
          )}
        {over && <span className="absolute -inset-y-2 w-0.5 bg-fg ring-1 ring-bg" style={{ left: at(capacityLb!) }} />}
      </div>
      <div className="num mt-1.5 flex flex-wrap justify-between gap-x-4 text-small text-muted">
        <span>
          Gerekli yakıt <span className="font-semibold text-fg">{formatLb(requiredLb)}</span>
          {ratio != null && (
            <span className={`ml-2 font-semibold ${stale ? 'text-muted' : LEVEL_TEXT[level]}`}>%{Math.round(ratio * 100)}</span>
          )}
        </span>
        <span>
          İç yakıt kapasitesi <span className="font-semibold text-fg">{formatLb(capacityLb)}</span>
        </span>
      </div>
    </div>
  )
}
