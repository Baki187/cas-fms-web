import type { ReactNode } from 'react'
import { labelClass } from './styles'

/** Girdiye verilecek erişilebilirlik nitelikleri: hata veya yardım metnine bağlar. */
export function describedBy(id: string, error?: string, hint?: string) {
  return {
    'aria-invalid': error ? true : undefined,
    'aria-describedby': error ? `${id}-error` : hint ? `${id}-hint` : undefined,
  }
}

interface FieldProps {
  /** Girdinin id'si; hata metninin testid'i "{id}-error" ya da `errorTestId`. */
  id: string
  label: string
  optional?: boolean
  hint?: string
  error?: string
  errorTestId?: string
  /** Girdinin sağında sabit yazan birim. */
  unit?: string
  children: ReactNode
}

/** Etiket, girdi ve altında tek satır: hata varsa hata, yoksa yardım metni. */
export default function Field({ id, label, optional, hint, error, errorTestId = `${id}-error`, unit, children }: FieldProps) {
  return (
    <div className="mb-2">
      <label htmlFor={id} className={labelClass}>
        {label}
        {optional && <span className="font-normal"> (isteğe bağlı)</span>}
      </label>
      <div className="relative">
        {children}
        {unit && (
          <span aria-hidden className="num pointer-events-none absolute inset-y-0 right-3 flex items-center text-small text-muted">
            {unit}
          </span>
        )}
      </div>
      <div className="mt-1 min-h-[1.125rem] text-small">
        {!error && hint && (
          <p id={`${id}-hint`} className="text-muted">
            {hint}
          </p>
        )}
        <p id={`${id}-error`} data-testid={errorTestId} className="text-danger">
          {error}
        </p>
      </div>
    </div>
  )
}
