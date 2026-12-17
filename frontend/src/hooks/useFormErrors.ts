import { useCallback, useState } from 'react'
import { ApiError, errorMessage } from '../api/client'

export interface FormErrors {
  /** Genel mesaj → error-banner. */
  message: string | null
  /** Alan bazlı mesajlar → ilgili alanın altında. Anahtarlar backend'deki alan adlarıdır (ör. weightLb). */
  fieldErrors: Record<string, string>
  /** Yakalanan hatayı ayrıştırır. */
  setFromError: (error: unknown) => void
  setMessage: (message: string | null) => void
  clear: () => void
}

/** Backend'in {status, message, fieldErrors} hata biçimini ekrana taşır. */
export function useFormErrors(): FormErrors {
  const [message, setMessage] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

  const setFromError = useCallback((error: unknown) => {
    setMessage(errorMessage(error))
    setFieldErrors(error instanceof ApiError ? error.fieldErrors : {})
  }, [])

  const clear = useCallback(() => {
    setMessage(null)
    setFieldErrors({})
  }, [])

  return { message, fieldErrors, setFromError, setMessage, clear }
}
