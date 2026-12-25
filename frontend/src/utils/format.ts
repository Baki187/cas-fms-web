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

const exactTr = new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 3 })

/** Tablo hücresi, birim başlıkta: "27.450" */
export function formatInteger(value: Num): string {
  return value == null ? '—' : integerTr.format(value)
}

/** Tablo hücresi, birim başlıkta: "108,9" */
export function formatOneDecimal(value: Num): string {
  return value == null ? '—' : oneDecimalTr.format(value)
}

/** Envanter tabloları: kayıtlı değer yuvarlanmadan, binlik ayraçlı ("2.000", "7,5") */
export function formatExact(value: Num): string {
  return value == null ? '—' : exactTr.format(value)
}

const positionTr = new Intl.NumberFormat('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 3 })

/** İstasyon konumu (metre, birim başlıkta): "-2,20" */
export function formatPosition(value: Num): string {
  return value == null ? '—' : positionTr.format(value)
}

/** Ağırlık / yakıt: "27.450 lb" */
export function formatLb(value: Num): string {
  return value == null ? '—' : `${formatInteger(value)} lb`
}

/** Yakıt akışı: "3.000 lb/saat" */
export function formatLbPerHr(value: Num): string {
  return value == null ? '—' : `${formatInteger(value)} lb/saat`
}

/** Mesafe: "123,4 NM" */
export function formatNm(value: Num): string {
  return value == null ? '—' : `${formatOneDecimal(value)} NM`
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
