/**
 * Backend'in LocalDateTime değeri ("2026-12-17T14:05:30.123") → "17.12.2026 14:05".
 * Saat dilimi dönüşümü yapılmaz: sunucu ne yazdıysa o gösterilir.
 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—'
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(value)
  if (!match) return value
  const [, year, month, day, hour, minute] = match
  return `${day}.${month}.${year} ${hour}:${minute}`
}

/**
 * İki LocalDateTime değerini karşılaştırır (a ≤ b). Kesir hanesi sayısı farklı olabilir
 * ("…:30.1" ile "…:30.100001"); bu yüzden kesir 9 haneye tamamlanıp metin olarak karşılaştırılır.
 */
export function isNotAfter(a: string, b: string): boolean {
  return normalizeTimestamp(a) <= normalizeTimestamp(b)
}

function normalizeTimestamp(value: string): string {
  const [main, fraction = ''] = value.split('.')
  return `${main.length === 16 ? `${main}:00` : main}.${fraction.padEnd(9, '0')}`
}

// --- Sayı biçimleri (CLAUDE.md "Sayı biçimi") ---
const integerTr = new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 0 })
const oneDecimalTr = new Intl.NumberFormat('tr-TR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })

type Num = number | null | undefined

/** Ağırlık / yakıt: "27.450 lb" */
export function formatLb(value: Num): string {
  return value == null ? '—' : `${integerTr.format(value)} lb`
}

/** Yakıt akışı: "3.000 lb/saat" */
export function formatLbPerHr(value: Num): string {
  return value == null ? '—' : `${integerTr.format(value)} lb/saat`
}

/** Mesafe: "123,4 NM" */
export function formatNm(value: Num): string {
  return value == null ? '—' : `${oneDecimalTr.format(value)} NM`
}

/** Hız: "450 kt" */
export function formatKt(value: Num): string {
  return value == null ? '—' : `${integerTr.format(value)} kt`
}

/** Drag index: tam sayı */
export function formatDrag(value: Num): string {
  return value == null ? '—' : integerTr.format(value)
}

/** Koordinat: 4 ondalık, nokta ayraçlı (girdi alanlarıyla aynı yazım) */
export function formatCoord(value: Num): string {
  return value == null ? '—' : value.toFixed(4)
}
