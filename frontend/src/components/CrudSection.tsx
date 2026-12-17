import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import type { CrudApi } from '../api/admin'
import { useApiData } from '../hooks/useApiData'
import { useFormErrors } from '../hooks/useFormErrors'
import type { FormErrors } from '../hooks/useFormErrors'
import { useToast } from '../context/ToastContext'
import ConfirmDialog from './ConfirmDialog'
import DataTable from './DataTable'
import type { Column } from './DataTable'
import FormFields, { emptyValues, toRequestBody, valuesFrom } from './FormFields'
import type { FieldDef, FormValues } from './FormFields'
import FormModal from './FormModal'
import { btnDanger, btnPrimary, btnSecondary } from './ui'

export interface RowContext {
  reload: () => Promise<void>
}

interface CrudSectionProps<T extends { id: number }> {
  /** data-testid öneki (ör. "munition"): munition-table, munition-add-button, munition-form-name ... */
  resource: string
  /** Bölüm başlığı (aynı sayfada birden fazla bölüm varsa). */
  heading?: string
  /** Tekil kayıt adı: "Harici Yük" → "Harici Yük Ekle", "Harici yük kaydedildi". */
  itemLabel: string
  /** Sabit olmalı (modül düzeyinde ya da useMemo ile); değişirse liste yeniden yüklenir. */
  api: CrudApi<T>
  columns: Column<T>[]
  fields: FieldDef[]
  /** Sayfa düzeyindeki hata (Page'in error-banner'ı). */
  pageErrors: FormErrors
  emptyMessage?: string
  /** Silme onayında gösterilecek kayıt adı. */
  describe: (row: T) => string
  /** Düzenle/Sil'den önce eklenecek ek satır eylemleri. */
  extraActions?: (row: T, context: RowContext) => ReactNode
  onRowClick?: (row: T) => void
  selectedId?: number | null
  /** Liste her yüklendiğinde (ör. seçili kayıt silindiyse seçimi temizlemek için). */
  onRowsChange?: (rows: T[]) => void
}

type Editing<T> = { mode: 'create' } | { mode: 'edit'; row: T }

/** Liste + ekle/düzenle formu + silme onayı. Tüm basit CRUD ekranları bunu kullanır. */
export default function CrudSection<T extends { id: number }>({
  resource,
  heading,
  itemLabel,
  api,
  columns,
  fields,
  pageErrors,
  emptyMessage,
  describe,
  extraActions,
  onRowClick,
  selectedId,
  onRowsChange,
}: CrudSectionProps<T>) {
  const showToast = useToast()
  const { data: rows, loading, error: loadError, reload } = useApiData(api.list)
  const formErrors = useFormErrors()
  const [editing, setEditing] = useState<Editing<T> | null>(null)
  const [values, setValues] = useState<FormValues>({})
  const [submitting, setSubmitting] = useState(false)
  const [deleting, setDeleting] = useState<T | null>(null)
  const [deleteBusy, setDeleteBusy] = useState(false)

  const { setFromError: setPageError, setMessage: setPageMessage, clear: clearPageError } = pageErrors

  useEffect(() => {
    if (loadError) setPageMessage(loadError)
  }, [loadError, setPageMessage])

  useEffect(() => {
    if (rows) onRowsChange?.(rows)
  }, [rows, onRowsChange])

  function openCreate() {
    clearPageError()
    formErrors.clear()
    setValues(emptyValues(fields))
    setEditing({ mode: 'create' })
  }

  function openEdit(row: T) {
    clearPageError()
    formErrors.clear()
    setValues(valuesFrom(fields, row))
    setEditing({ mode: 'edit', row })
  }

  async function handleSubmit() {
    if (!editing) return
    setSubmitting(true)
    formErrors.clear()
    try {
      const body = toRequestBody(fields, values)
      if (editing.mode === 'create') {
        await api.create!(body)
        showToast(`${itemLabel} eklendi`)
      } else {
        await api.update!(editing.row.id, body)
        showToast(`${itemLabel} güncellendi`)
      }
      setEditing(null)
      await reload()
    } catch (e) {
      formErrors.setFromError(e)
    } finally {
      setSubmitting(false)
    }
  }

  async function handleDelete() {
    if (!deleting) return
    setDeleteBusy(true)
    try {
      await api.remove!(deleting.id)
      clearPageError()
      showToast(`${itemLabel} silindi`)
      await reload()
    } catch (e) {
      // Ör. 409 "görevde kullanılıyor" → sayfanın üstündeki error-banner
      setPageError(e)
    } finally {
      setDeleteBusy(false)
      setDeleting(null)
    }
  }

  // Formda karşılığı olmayan alan hataları da kaybolmasın: genel mesaja eklenir
  const fieldNames = new Set(fields.map((f) => f.name))
  const orphanErrors = Object.entries(formErrors.fieldErrors)
    .filter(([name]) => !fieldNames.has(name))
    .map(([, message]) => message)
  const modalError = formErrors.message ? [formErrors.message, ...orphanErrors].join(' — ') : null

  const hasRowActions = Boolean(extraActions || api.update || api.remove)

  return (
    <div className="mb-8">
      <div className="mb-3 flex items-center justify-between gap-4">
        {heading ? (
          <h2 className="font-mono text-sm font-bold uppercase tracking-widest text-fg">{heading}</h2>
        ) : (
          <span />
        )}
        {api.create && (
          <button type="button" data-testid={`${resource}-add-button`} onClick={openCreate} className={btnPrimary}>
            + {itemLabel} Ekle
          </button>
        )}
      </div>

      <DataTable
        resource={resource}
        columns={columns}
        rows={rows}
        loading={loading}
        emptyMessage={emptyMessage}
        onRowClick={onRowClick}
        selectedId={selectedId}
        actions={
          hasRowActions
            ? (row) => (
                <>
                  {extraActions?.(row, { reload })}
                  {api.update && (
                    <button
                      type="button"
                      data-testid={`${resource}-edit-${row.id}`}
                      onClick={() => openEdit(row)}
                      className={btnSecondary}
                    >
                      Düzenle
                    </button>
                  )}
                  {api.remove && (
                    <button
                      type="button"
                      data-testid={`${resource}-delete-${row.id}`}
                      onClick={() => setDeleting(row)}
                      className={btnDanger}
                    >
                      Sil
                    </button>
                  )}
                </>
              )
            : undefined
        }
      />

      {editing && (
        <FormModal
          title={editing.mode === 'create' ? `${itemLabel} Ekle` : `${itemLabel} Düzenle`}
          resource={resource}
          error={modalError}
          submitting={submitting}
          onSubmit={handleSubmit}
          onClose={() => setEditing(null)}
        >
          <FormFields
            resource={resource}
            fields={fields}
            values={values}
            errors={formErrors.fieldErrors}
            onChange={(name, value) => setValues((prev) => ({ ...prev, [name]: value }))}
          />
        </FormModal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`${itemLabel} Sil`}
          message={`"${describe(deleting)}" silinsin mi? Bu işlem geri alınamaz.`}
          confirmLabel="Sil"
          busy={deleteBusy}
          onConfirm={handleDelete}
          onCancel={() => setDeleting(null)}
        />
      )}
    </div>
  )
}
