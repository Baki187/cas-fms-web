/**
 * Tüm API çağrıları bu yardımcı üzerinden yapılır.
 * - Aynı origin'e gider (geliştirmede Vite proxy'si, üretimde Spring Boot), oturum çerezi gönderilir.
 * - Değiştirici isteklerde (POST/PUT/PATCH/DELETE) XSRF-TOKEN çerezindeki değer X-XSRF-TOKEN başlığıyla gönderilir.
 * - Hata yanıtındaki {"message": "..."} ApiError olarak fırlatılır.
 */
export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

const SAFE_METHODS = ['GET', 'HEAD', 'OPTIONS']

function readCookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((row) => row.startsWith(`${name}=`))
    ?.split('=')[1]
}

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body) {
    headers.set('Content-Type', 'application/json')
  }
  if (!SAFE_METHODS.includes(method)) {
    const xsrfToken = readCookie('XSRF-TOKEN')
    if (xsrfToken) {
      headers.set('X-XSRF-TOKEN', decodeURIComponent(xsrfToken))
    }
  }

  const response = await fetch(path, { ...init, method, headers, credentials: 'include' })

  if (!response.ok) {
    let message = `İstek başarısız: ${response.status}`
    let fieldErrors: Record<string, string> = {}
    try {
      const body = await response.json()
      if (body?.message) message = body.message
      if (body?.errors) fieldErrors = body.errors
    } catch {
      // gövde JSON değil; varsayılan mesaj kalır
    }
    throw new ApiError(response.status, message, fieldErrors)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}
