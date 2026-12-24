/**
 * Tüm API çağrıları bu yardımcı üzerinden yapılır.
 * - Aynı origin'e gider (geliştirmede Vite proxy'si, üretimde Spring Boot), oturum çerezi gönderilir.
 * - Değiştirici isteklerde (POST/PUT/PATCH/DELETE) XSRF-TOKEN çerezindeki değer X-XSRF-TOKEN başlığıyla gönderilir.
 * - Backend'in hata biçimi {"status", "message", "fieldErrors"} burada tek yerde ayrıştırılır ve ApiError olarak fırlatılır.
 * - /api/auth dışındaki bir istek 401 dönerse oturum düşmüş demektir → kayıtlı işleyici çağrılır (AuthContext → /login).
 * - /api/auth dışındaki bir istek 503 dönerse bakım modu açılmıştır → oturum kapatılır (REQ-SYS-02).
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

let unauthorizedHandler: (() => void) | null = null

/** Oturum düştüğünde (401) çağrılacak işleyiciyi kaydeder. */
export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

let maintenanceHandler: (() => void) | null = null

/** Bakım modu yanıtında (503) çağrılacak işleyiciyi kaydeder. */
export function setMaintenanceHandler(handler: (() => void) | null): void {
  maintenanceHandler = handler
}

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
    let fromBackend = false
    try {
      const body = await response.json()
      if (typeof body?.message === 'string') {
        message = body.message
        fromBackend = true
      }
      if (body?.fieldErrors && typeof body.fieldErrors === 'object') fieldErrors = body.fieldErrors
    } catch {
      // gövde JSON değil; varsayılan mesaj kalır
    }
    // Giriş ve /me çağrılarındaki 401 beklenen bir durumdur; diğerlerinde oturum düşmüştür
    if (response.status === 401 && !path.startsWith('/api/auth/')) {
      unauthorizedHandler?.()
    }
    // Uygulamanın önündeki vekil sunucunun kendi 503'ü (gövdesi bizim biçimimizde değildir) bakım sayılmaz
    if (response.status === 503 && fromBackend && !path.startsWith('/api/auth/')) {
      maintenanceHandler?.()
    }
    throw new ApiError(response.status, message, fieldErrors)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

/** JSON gövdeli istek kısayolları. */
export const api = {
  get: <T>(path: string) => apiFetch<T>(path),
  post: <T>(path: string, body: unknown) => apiFetch<T>(path, { method: 'POST', body: JSON.stringify(body) }),
  put: <T>(path: string, body: unknown) => apiFetch<T>(path, { method: 'PUT', body: JSON.stringify(body) }),
  patch: <T>(path: string, body?: unknown) =>
    apiFetch<T>(path, { method: 'PATCH', body: body === undefined ? undefined : JSON.stringify(body) }),
  delete: (path: string) => apiFetch<void>(path, { method: 'DELETE' }),
}

/** Herhangi bir hatayı kullanıcıya gösterilebilir Türkçe mesaja çevirir. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message
  return 'Sunucuya ulaşılamadı'
}

/**
 * Genel mesaj + alan hataları tek metinde ("Geçersiz istek — Enlem zorunludur").
 * Alanı formda karşılığı olmayan istekler (liste gövdeleri vb.) için.
 */
export function errorMessageWithFields(error: unknown): string {
  const base = errorMessage(error)
  if (!(error instanceof ApiError)) return base
  const details = [...new Set(Object.values(error.fieldErrors))]
  return details.length > 0 ? `${base} — ${details.join('; ')}` : base
}
