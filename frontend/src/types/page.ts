/** Sayfalı yanıt (backend PageResponse); page 0'dan başlar. */
export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
