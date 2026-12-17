import type { ReactNode } from 'react'

export interface Column<T> {
  header: string
  /** Hücre içeriği. */
  render: (row: T) => ReactNode
  /** Sayısal sütunlar sağa yaslı ve monospace. */
  numeric?: boolean
  className?: string
}

interface DataTableProps<T extends { id: number }> {
  /** data-testid öneki: tablo "{resource}-table", satır "{resource}-row-{id}". */
  resource: string
  columns: Column<T>[]
  rows: T[] | null
  loading?: boolean
  emptyMessage?: string
  /** Satır sonundaki eylem butonları. */
  actions?: (row: T) => ReactNode
  onRowClick?: (row: T) => void
  selectedId?: number | null
}

/** Ortak tablo: sütun tanımı, yükleniyor ve boş durum mesajları. */
export default function DataTable<T extends { id: number }>({
  resource,
  columns,
  rows,
  loading = false,
  emptyMessage = 'Kayıt bulunamadı',
  actions,
  onRowClick,
  selectedId,
}: DataTableProps<T>) {
  const colSpan = columns.length + (actions ? 1 : 0)
  const showLoading = loading && (rows === null || rows.length === 0)

  return (
    <div className="overflow-x-auto border border-line">
      <table data-testid={`${resource}-table`} className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-line bg-bg text-left">
            {columns.map((col) => (
              <th
                key={col.header}
                className={`px-3 py-2 text-xs font-normal uppercase tracking-wider text-muted ${col.numeric ? 'text-right' : ''}`}
              >
                {col.header}
              </th>
            ))}
            {actions && <th className="px-3 py-2 text-right text-xs font-normal uppercase tracking-wider text-muted">İşlemler</th>}
          </tr>
        </thead>
        <tbody>
          {showLoading && (
            <tr>
              <td data-testid={`${resource}-loading`} colSpan={colSpan} className="px-3 py-6 text-center font-mono text-xs tracking-wider text-muted">
                YÜKLENİYOR…
              </td>
            </tr>
          )}
          {!showLoading && rows !== null && rows.length === 0 && (
            <tr>
              <td data-testid={`${resource}-empty`} colSpan={colSpan} className="px-3 py-6 text-center text-muted">
                {emptyMessage}
              </td>
            </tr>
          )}
          {rows?.map((row) => (
            <tr
              key={row.id}
              data-testid={`${resource}-row-${row.id}`}
              data-selected={selectedId === row.id ? 'true' : undefined}
              onClick={onRowClick ? () => onRowClick(row) : undefined}
              className={`border-b border-line last:border-b-0 ${onRowClick ? 'cursor-pointer hover:bg-bg' : ''} ${
                selectedId === row.id ? 'bg-accent/10 outline outline-1 -outline-offset-1 outline-accent' : ''
              }`}
            >
              {columns.map((col) => (
                <td key={col.header} className={`px-3 py-2 ${col.numeric ? 'text-right font-mono' : ''} ${col.className ?? ''}`}>
                  {col.render(row)}
                </td>
              ))}
              {actions && (
                // Eylem butonlarına tıklamak satırı seçmesin
                <td className="px-3 py-2" onClick={(e) => e.stopPropagation()}>
                  <div className="flex justify-end gap-2">{actions(row)}</div>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
