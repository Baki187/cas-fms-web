import { threatTypesApi } from '../../api/admin'
import CrudSection from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import Page from '../../components/Page'
import { useFormErrors } from '../../hooks/useFormErrors'
import type { ThreatType } from '../../types/admin'

const FIELDS: FieldDef[] = [
  { name: 'name', label: 'Ad', type: 'text' },
  { name: 'engagementRadiusNm', label: 'Yarıçap (NM)', type: 'number' },
]

const COLUMNS: Column<ThreatType>[] = [
  { header: 'Ad', render: (t) => t.name },
  { header: 'Yarıçap (NM)', render: (t) => t.engagementRadiusNm, numeric: true },
]

/** /admin/zone-types — Kısıtlı Bölge Tipleri (backend: threat-types, REQ-INV-06). */
export default function ZoneTypesPage() {
  const pageErrors = useFormErrors()
  return (
    <Page title="Kısıtlı Bölge Tipleri" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <CrudSection<ThreatType>
        resource="zone-type"
        itemLabel="Bölge Tipi"
        api={threatTypesApi}
        columns={COLUMNS}
        fields={FIELDS}
        pageErrors={pageErrors}
        emptyMessage="Kayıtlı bölge tipi yok"
        describe={(t) => t.name}
      />
    </Page>
  )
}
