import { useCallback, useEffect, useState } from 'react'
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
 */
export function useApiData<T>(loader: () => Promise<T>): ApiData<T> {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(async () => {
    setLoading(true)
    try {
      setData(await loader())
      setError(null)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setLoading(false)
    }
  }, [loader])

  useEffect(() => {
    void reload()
  }, [reload])

  return { data, loading, error, reload }
}
