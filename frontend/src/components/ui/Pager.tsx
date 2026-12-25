import Button from './Button'

interface PagerProps {
  /** data-testid öneki: "{prefix}-prev", "{prefix}-page-info", "{prefix}-next". */
  prefix: string
  /** 0'dan başlar. */
  page: number
  totalPages: number
  loading: boolean
  onChange: (page: number) => void
}

/** Önceki / sonraki sayfa. */
export default function Pager({ prefix, page, totalPages, loading, onChange }: PagerProps) {
  return (
    <div className="mt-3 flex items-center justify-end gap-3">
      <Button data-testid={`${prefix}-prev`} disabled={loading || page === 0} onClick={() => onChange(page - 1)}>
        Önceki
      </Button>
      <span data-testid={`${prefix}-page-info`} className="num text-muted">
        {page + 1} / {Math.max(1, totalPages)}
      </span>
      <Button data-testid={`${prefix}-next`} disabled={loading || page + 1 >= totalPages} onClick={() => onChange(page + 1)}>
        Sonraki
      </Button>
    </div>
  )
}
