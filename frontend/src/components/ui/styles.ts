/** Ortak Tailwind sınıfları: buton ve girdiler her ekranda aynı görünür. */

export type ButtonVariant = 'primary' | 'secondary' | 'danger' | 'danger-solid' | 'quiet'
export type ButtonSize = 'md' | 'lg' | 'xl'

const BUTTON_VARIANTS: Record<ButtonVariant, string> = {
  primary: 'border-action bg-action text-bg enabled:hover:bg-action/85',
  secondary: 'border-control text-fg enabled:hover:border-action enabled:hover:text-action',
  danger: 'border-danger/60 text-danger enabled:hover:border-danger enabled:hover:bg-danger/15',
  'danger-solid': 'border-danger bg-danger text-bg enabled:hover:bg-danger/85',
  quiet: 'border-transparent text-action enabled:hover:bg-inset',
}

/** md: varsayılan, lg: sayfanın ana eylemi, xl: pilot ekranı (en az 48 px). */
const BUTTON_SIZES: Record<ButtonSize, string> = {
  md: 'h-9 px-3.5 text-body',
  lg: 'h-10 px-5 text-body',
  xl: 'min-h-12 px-7 text-sub',
}

const buttonBase =
  'inline-flex shrink-0 items-center justify-center gap-2 rounded-control border font-display font-semibold whitespace-nowrap transition-colors duration-150 ' +
  // Pasif buton soluklaştırılmaz: metni okunur kalır
  'disabled:cursor-not-allowed disabled:border-line disabled:bg-inset disabled:text-muted'

export function buttonClass(variant: ButtonVariant = 'secondary', size: ButtonSize = 'md'): string {
  return `${buttonBase} ${BUTTON_VARIANTS[variant]} ${BUTTON_SIZES[size]}`
}

/** Buton görünümlü bağlantı (`enabled:` bağlantılarda çalışmaz). */
export function linkButtonClass(size: ButtonSize = 'md'): string {
  return `${buttonBase} border-action bg-action text-bg hover:bg-action/85 ${BUTTON_SIZES[size]}`
}

/** Yüksekliği olmayan girdi görünümü (textarea); genişlik kullanan yerde verilir. */
export const fieldClass =
  'rounded-control border border-control bg-bg text-body text-fg placeholder:text-muted/80 ' +
  'focus:border-action focus:outline-2 focus:outline-offset-0 focus:outline-action aria-invalid:border-danger ' +
  'disabled:cursor-not-allowed disabled:border-line disabled:bg-panel disabled:text-muted'
export const inputClass = `${fieldClass} h-9 px-3`
export const selectClass = `${fieldClass} select-arrow h-9 pl-3`
export const labelClass = 'mb-1 block text-small font-medium text-muted'
export const linkClass = 'text-action hover:underline'

/** Elle yazılmış (düzenlenebilir) tabloların başlık hücresi; DataTable ile aynı görünüm. */
export const thClass = 'px-3 py-2 text-left font-display text-small font-semibold text-muted whitespace-nowrap'

/** "weightLb" → "weight-lb" (data-testid'ler kebab-case). */
export function kebab(name: string): string {
  return name.replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase()
}
