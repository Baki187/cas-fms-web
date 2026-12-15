/**
 * Tüm API çağrıları bu yardımcı üzerinden yapılır.
 * Aynı origin'e gider (geliştirmede Vite proxy'si, üretimde Spring Boot), oturum çerezi gönderilir.
 */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(path, {
    ...init,
    credentials: 'include',
    headers: {
      Accept: 'application/json',
      ...(init.body ? { 'Content-Type': 'application/json' } : {}),
      ...init.headers,
    },
  })

  if (!response.ok) {
    throw new ApiError(response.status, `İstek başarısız: ${response.status}`)
  }
  return (await response.json()) as T
}
