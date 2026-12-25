import { munitionsApi } from '../../api/admin'
import CrudSection from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import Page from '../../components/Page'
import { useFormErrors } from '../../hooks/useFormErrors'
import { MUNITION_CATEGORY_LABELS } from '../../types/admin'
import type { Munition, MunitionCategory } from '../../types/admin'
import { formatExact } from '../../utils/format'

const CATEGORIES = Object.keys(MUNITION_CATEGORY_LABELS) as MunitionCategory[]

const FIELDS: FieldDef[] = [
  { name: 'name', label: 'Ad', type: 'text' },
  {
    name: 'category',
    label: 'Kategori',
    type: 'select',
    options: CATEGORIES.map((c) => ({ value: c, label: MUNITION_CATEGORY_LABELS[c] })),
  },
  { name: 'weightLb', label: 'Ağırlık', type: 'number', unit: 'lb' },
  { name: 'dragIndex', label: 'Drag index', type: 'number' },
  { name: 'modelFile', label: '3D model dosyası', type: 'text', optional: true, placeholder: 'ör. mk82.glb' },
]

const COLUMNS: Column<Munition>[] = [
  { header: 'Ad', render: (m) => m.name },
  { header: 'Kategori', render: (m) => MUNITION_CATEGORY_LABELS[m.category] ?? m.category },
  { header: 'Ağırlık (lb)', render: (m) => formatExact(m.weightLb), numeric: true },
  { header: 'Drag index', render: (m) => formatExact(m.dragIndex), numeric: true },
  { header: 'Model', render: (m) => m.modelFile ?? '—', className: 'text-muted' },
]

/** /admin/munitions — Harici Yükler (REQ-INV-01). */
export default function MunitionsPage() {
  const pageErrors = useFormErrors()
  return (
    <Page title="Harici yükler" section="Envanter" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <CrudSection<Munition>
        resource="munition"
        itemLabel="Harici yük"
        api={munitionsApi}
        columns={COLUMNS}
        fields={FIELDS}
        pageErrors={pageErrors}
        emptyMessage="Kayıtlı harici yük yok"
        describe={(m) => m.name}
      />
    </Page>
  )
}
