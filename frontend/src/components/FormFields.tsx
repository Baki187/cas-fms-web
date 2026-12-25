import Field, { describedBy } from './ui/Field'
import { inputClass, kebab, selectClass } from './ui/styles'

export interface SelectOption {
  value: string
  label: string
}

/**
 * Form alanı tanımı. `name` backend'deki alan adıdır (fieldErrors anahtarı da odur).
 * - text / password: metin; `optional` ise boş metin null gönderilir
 * - number: sayı; boşsa null gönderilir (zorunluluk mesajını backend verir)
 * - select: `numeric` ise seçilen değer sayıya çevrilir (ör. airBaseId)
 */
export interface FieldDef {
  name: string
  label: string
  type: 'text' | 'password' | 'number' | 'select'
  options?: SelectOption[]
  numeric?: boolean
  optional?: boolean
  /** Yalnızca örnek değer; kurallar `hint` ile yazılır (yazmaya başlayınca kaybolmaz). */
  placeholder?: string
  hint?: string
  /** Girdinin sağında yazan birim (ör. "lb"). */
  unit?: string
}

export type FormValues = Record<string, string>

/** Boş form değerleri; select alanlarında ilk seçenek değil, "Seçiniz" gelir. */
export function emptyValues(fields: FieldDef[]): FormValues {
  return Object.fromEntries(fields.map((f) => [f.name, '']))
}

/** Var olan kaydı form değerlerine çevirir. */
export function valuesFrom(fields: FieldDef[], item: object): FormValues {
  const record = item as Record<string, unknown>
  return Object.fromEntries(fields.map((f) => [f.name, record[f.name] == null ? '' : String(record[f.name])]))
}

/** Form değerlerini istek gövdesine çevirir. */
export function toRequestBody(fields: FieldDef[], values: FormValues): Record<string, unknown> {
  const body: Record<string, unknown> = {}
  for (const field of fields) {
    const raw = values[field.name] ?? ''
    const trimmed = raw.trim()
    if (field.type === 'number' || (field.type === 'select' && field.numeric)) {
      body[field.name] = trimmed === '' ? null : Number(trimmed)
    } else if (field.type === 'select') {
      body[field.name] = trimmed === '' ? null : trimmed
    } else if (field.optional) {
      body[field.name] = trimmed === '' ? null : raw
    } else {
      body[field.name] = raw
    }
  }
  return body
}

interface FormFieldsProps {
  /** data-testid öneki: alan "{resource}-form-{alan}", hata "{resource}-form-{alan}-error". */
  resource: string
  fields: FieldDef[]
  values: FormValues
  errors: Record<string, string>
  onChange: (name: string, value: string) => void
}

/** Alan tanımlarından form girdilerini çizer; alan hatası kırmızı olarak altında görünür. */
export default function FormFields({ resource, fields, values, errors, onChange }: FormFieldsProps) {
  return (
    <div className="grid gap-x-4 sm:grid-cols-2">
      {fields.map((field) => {
        const id = `${resource}-form-${kebab(field.name)}`
        const error = errors[field.name]
        const common = {
          id,
          'data-testid': id,
          value: values[field.name] ?? '',
          ...describedBy(id, error, field.hint),
        }
        return (
          <Field key={field.name} id={id} label={field.label} optional={field.optional} hint={field.hint} error={error} unit={field.unit}>
            {field.type === 'select' ? (
              <select {...common} onChange={(e) => onChange(field.name, e.target.value)} className={`${selectClass} w-full`}>
                <option value="">Seçiniz</option>
                {field.options?.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            ) : (
              <input
                {...common}
                type={field.type}
                step={field.type === 'number' ? 'any' : undefined}
                autoComplete={field.type === 'password' ? 'new-password' : 'off'}
                placeholder={field.placeholder}
                onChange={(e) => onChange(field.name, e.target.value)}
                className={`${inputClass} w-full ${field.type === 'number' ? 'num' : ''} ${field.unit ? 'pr-16' : ''}`}
              />
            )}
          </Field>
        )
      })}
    </div>
  )
}
