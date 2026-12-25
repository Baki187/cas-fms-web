import type { ButtonHTMLAttributes } from 'react'
import type { LucideIcon } from 'lucide-react'
import { buttonClass } from './styles'
import type { ButtonSize, ButtonVariant } from './styles'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant
  size?: ButtonSize
  icon?: LucideIcon
}

/** Ortak buton. Bir görünümde tek birincil buton bulunur. */
export default function Button({ variant, size, icon: Icon, className = '', children, type = 'button', ...rest }: ButtonProps) {
  return (
    <button type={type} className={`${buttonClass(variant, size)} ${className}`} {...rest}>
      {Icon && <Icon aria-hidden size={17} strokeWidth={2} />}
      {children}
    </button>
  )
}

interface IconButtonProps extends Omit<ButtonProps, 'children'> {
  icon: LucideIcon
  /** Ekran okuyucu metni ve ipucu. */
  label: string
}

/** Yalnızca ikon: dar satırlar ve harita araç çubuğu. */
export function IconButton({ label, className = '', title, ...rest }: IconButtonProps) {
  return <Button aria-label={label} title={title ?? label} className={`w-9 px-0! ${className}`} {...rest} />
}
