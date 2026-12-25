import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../api/client'

interface ApiData<T> {
  data: T | null
  loading: boolean
  /** Yükleme hatasının Türkçe mesajı. */
  error: string | null
  reload: () => Promise<void>
}

/**
 * Bir GET çağrısının sonucunu yükler. `loader` değiştiğinde yeniden yükler;
 * bu yüzden çağıran taraf onu useCallback ile (veya bileşen dışında) sabit tutmalıdır.
 * Üst üste gelen isteklerde yalnızca sonuncunun yanıtı kullanılır (ör. filtre hızlıca değişince).
 */
export function useApiData<T>(loader: () => Promise<T>): ApiData<T> {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const lastRequest = useRef(0)

  const reload = useCallback(async () => {
    const request = ++lastRequest.current
    setLoading(true)
    try {
      const result = await loader()
      if (request !== lastRequest.current) return
      setData(result)
      setError(null)
    } catch (e) {
      if (request === lastRequest.current) setError(errorMessage(e))
    } finally {
      if (request === lastRequest.current) setLoading(false)
    }
  }, [loader])

  useEffect(() => {
    void reload()
  }, [reload])

  return { data, loading, error, reload }
}
