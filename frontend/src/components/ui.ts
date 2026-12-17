/** Ortak Tailwind sınıfları: tüm ekranlarda aynı görünüm. */

const buttonBase =
  'border px-3 py-1.5 font-mono text-xs font-bold uppercase tracking-widest disabled:cursor-not-allowed disabled:opacity-40'

export const btnPrimary = `${buttonBase} border-accent bg-accent/10 text-accent enabled:hover:bg-accent enabled:hover:text-bg`
export const btnSecondary = `${buttonBase} border-line text-fg enabled:hover:border-fg`
export const btnDanger = `${buttonBase} border-danger/60 text-danger enabled:hover:bg-danger enabled:hover:text-bg`
export const btnWarn = `${buttonBase} border-warn/60 text-warn enabled:hover:bg-warn enabled:hover:text-bg`

export const inputBase = 'w-full border bg-bg px-3 py-2 text-sm text-fg outline-none focus:border-accent'
export const labelClass = 'mb-1 block text-xs uppercase tracking-wider text-muted'

/** "weightLb" → "weight-lb" (data-testid'ler kebab-case). */
export function kebab(name: string): string {
  return name.replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase()
}
