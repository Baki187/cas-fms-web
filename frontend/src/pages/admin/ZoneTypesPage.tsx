import { useState } from 'react'
import { threatTypesApi } from '../../api/admin'
import CrudSection from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import Page from '../../components/Page'
import RadiusRings from '../../components/RadiusRings'
import Panel from '../../components/ui/Panel'
import { useFormErrors } from '../../hooks/useFormErrors'
import type { ThreatType } from '../../types/admin'
import { formatExact } from '../../utils/format'

const FIELDS: FieldDef[] = [
  { name: 'name', label: 'Ad', type: 'text' },
  { name: 'engagementRadiusNm', label: 'Yarıçap', type: 'number', unit: 'NM' },
]

const COLUMNS: Column<ThreatType>[] = [
  { header: 'Ad', render: (t) => t.name },
  { header: 'Yarıçap (NM)', render: (t) => formatExact(t.engagementRadiusNm), numeric: true },
]

/** /admin/zone-types — Kısıtlı Bölge Tipleri (backend: threat-types, REQ-INV-06). */
export default function ZoneTypesPage() {
  const pageErrors = useFormErrors()
  const [types, setTypes] = useState<ThreatType[]>([])
  return (
    <Page title="Kısıtlı bölge tipleri" section="Envanter" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,45rem)_minmax(0,1fr)]">
        <div className="min-w-0">
          <CrudSection<ThreatType>
            resource="zone-type"
            itemLabel="Bölge tipi"
            api={threatTypesApi}
            columns={COLUMNS}
            fields={FIELDS}
            pageErrors={pageErrors}
            emptyMessage="Kayıtlı bölge tipi yok"
            describe={(t) => t.name}
            onRowsChange={setTypes}
          />
        </div>
        {types.length > 0 && (
          <Panel title="Yarıçap karşılaştırması">
            <RadiusRings rings={types.map((t) => ({ id: t.id, name: t.name, radiusNm: t.engagementRadiusNm }))} />
          </Panel>
        )}
      </div>
    </Page>
  )
}
