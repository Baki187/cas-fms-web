import type { KeyboardEvent, ReactNode } from 'react'
import EmptyState from './ui/EmptyState'

export interface Column<T> {
  /** Birim varsa başlıkta yazılır: "Ağırlık (lb)". */
  header: string
  /** Hücre içeriği. */
  render: (row: T) => ReactNode
  /** Sayısal sütunlar sağa yaslı, rakamlar eşit genişlikte. */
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
  /** Boş tabloda gösterilecek eylem butonu. */
  emptyAction?: ReactNode
  /** Satır sonundaki eylem butonları. */
  actions?: (row: T) => ReactNode
  onRowClick?: (row: T) => void
  selectedId?: number | null
  /** Panelin içindeki tablo kendi çerçevesini çizmez. */
  framed?: boolean
}

const SKELETON_ROWS = [0, 1, 2]

/** Ortak tablo: sütun tanımı, yükleniyor ve boş durum. Tıklanabilir satırlar klavyeyle de açılır (Tab + Enter). */
export default function DataTable<T extends { id: number }>({
  resource,
  columns,
  rows,
  loading = false,
  emptyMessage = 'Kayıt bulunamadı',
  emptyAction,
  actions,
  onRowClick,
  selectedId,
  framed = true,
}: DataTableProps<T>) {
  const colSpan = columns.length + (actions ? 1 : 0)
  const showLoading = loading && (rows === null || rows.length === 0)
  const th = 'h-10 px-3 font-display text-small font-semibold text-muted'

  return (
    <div className={`overflow-x-auto ${framed ? 'rounded-panel border border-line bg-panel' : ''}`}>
      <table data-testid={`${resource}-table`} className="w-full border-collapse">
        <thead>
          <tr className="bg-inset text-left">
            {columns.map((col) => (
              <th key={col.header} scope="col" className={`${th} ${col.numeric ? 'text-right' : ''}`}>
                {col.header}
              </th>
            ))}
            {actions && (
              <th scope="col" className={`${th} text-right`}>
                İşlemler
              </th>
            )}
          </tr>
        </thead>
        <tbody>
          {showLoading && (
            <tr>
              <td data-testid={`${resource}-loading`} colSpan={colSpan} className="row-cell px-3 text-muted">
                Yükleniyor…
              </td>
            </tr>
          )}
          {showLoading &&
            SKELETON_ROWS.map((n) => (
              <tr key={`skeleton-${n}`} aria-hidden className="border-t border-line">
                <td colSpan={colSpan} className="row-cell px-3">
                  <div className="h-4 rounded-panel bg-inset/60" />
                </td>
              </tr>
            ))}
          {!showLoading && rows !== null && rows.length === 0 && (
            <tr>
              <td data-testid={`${resource}-empty`} colSpan={colSpan}>
                <EmptyState action={emptyAction}>{emptyMessage}</EmptyState>
              </td>
            </tr>
          )}
          {rows?.map((row) => {
            const selected = selectedId === row.id
            return (
              <tr
                key={row.id}
                data-testid={`${resource}-row-${row.id}`}
                data-selected={selected ? 'true' : undefined}
                onClick={onRowClick ? () => onRowClick(row) : undefined}
                tabIndex={onRowClick ? 0 : undefined}
                onKeyDown={
                  onRowClick
                    ? (e: KeyboardEvent) => {
                        // Satırın içindeki butonların Enter'ı satırı açmasın
                        if (e.key === 'Enter' && e.target === e.currentTarget) onRowClick(row)
                      }
                    : undefined
                }
                className={`border-t border-line focus-visible:-outline-offset-2 ${onRowClick ? 'cursor-pointer' : ''} ${
                  selected ? 'bg-action/10 [&>td:first-child]:shadow-[inset_3px_0_0_var(--color-action)]' : 'hover:bg-inset/60'
                }`}
              >
                {columns.map((col) => (
                  <td key={col.header} className={`row-cell px-3 ${col.numeric ? 'num text-right whitespace-nowrap' : ''} ${col.className ?? ''}`}>
                    {col.render(row)}
                  </td>
                ))}
                {actions && (
                  // Eylem butonlarına tıklamak satırı seçmesin
                  <td className="row-cell px-3" onClick={(e) => e.stopPropagation()}>
                    <div className="flex justify-end gap-2">{actions(row)}</div>
                  </td>
                )}
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
