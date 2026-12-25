import { useState } from 'react'
import { aircraftApi, aircraftTypesApi, airBasesApi, squadronsApi } from '../../api/admin'
import CrudSection from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import Page from '../../components/Page'
import Tabs from '../../components/ui/Tabs'
import { useApiData } from '../../hooks/useApiData'
import { useFormErrors } from '../../hooks/useFormErrors'
import type { FormErrors } from '../../hooks/useFormErrors'
import type { AirBase, Aircraft, Squadron } from '../../types/admin'
import { formatCoord } from '../../utils/format'

type Tab = 'bases' | 'squadrons' | 'aircraft'

const TABS: { key: Tab; label: string }[] = [
  { key: 'bases', label: 'Üsler' },
  { key: 'squadrons', label: 'Filolar' },
  { key: 'aircraft', label: 'Uçaklar' },
]

/** /admin/fleet — Üs / Filo / Uçak (REQ-INV-05). Her sekme açıldığında kendi listesini yeniden yükler. */
export default function FleetPage() {
  const pageErrors = useFormErrors()
  const [tab, setTab] = useState<Tab>('bases')

  function selectTab(next: Tab) {
    pageErrors.clear()
    setTab(next)
  }

  return (
    <Page title="Üs / filo / uçak" section="Envanter" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <Tabs prefix="fleet-tab" label="Envanter türü" tabs={TABS} selected={tab} onSelect={selectTab} />

      {tab === 'bases' && <BasesTab pageErrors={pageErrors} />}
      {tab === 'squadrons' && <SquadronsTab pageErrors={pageErrors} />}
      {tab === 'aircraft' && <AircraftTab pageErrors={pageErrors} />}
    </Page>
  )
}

// --- Üsler ---
const BASE_FIELDS: FieldDef[] = [
  { name: 'name', label: 'Ad', type: 'text' },
  { name: 'icaoCode', label: 'ICAO kodu', type: 'text', hint: '4 büyük harf', placeholder: 'LTAG' },
  { name: 'latitude', label: 'Enlem', type: 'number', unit: '°', hint: '−90 ile 90 arası' },
  { name: 'longitude', label: 'Boylam', type: 'number', unit: '°', hint: '−180 ile 180 arası' },
]

const BASE_COLUMNS: Column<AirBase>[] = [
  { header: 'Ad', render: (b) => b.name },
  { header: 'ICAO', render: (b) => b.icaoCode, className: 'num font-semibold' },
  { header: 'Enlem (°)', render: (b) => formatCoord(b.latitude), numeric: true },
  { header: 'Boylam (°)', render: (b) => formatCoord(b.longitude), numeric: true },
]

function BasesTab({ pageErrors }: { pageErrors: FormErrors }) {
  return (
    <CrudSection<AirBase>
      resource="base"
      itemLabel="Üs"
      api={airBasesApi}
      columns={BASE_COLUMNS}
      fields={BASE_FIELDS}
      pageErrors={pageErrors}
      emptyMessage="Kayıtlı üs yok"
      describe={(b) => `${b.name} (${b.icaoCode})`}
    />
  )
}

// --- Filolar ---
const SQUADRON_COLUMNS: Column<Squadron>[] = [
  { header: 'Ad', render: (s) => s.name },
  { header: 'Üs', render: (s) => s.airBaseName },
]

function SquadronsTab({ pageErrors }: { pageErrors: FormErrors }) {
  const { data: bases } = useApiData(airBasesApi.list)
  const fields: FieldDef[] = [
    { name: 'name', label: 'Ad', type: 'text' },
    {
      name: 'airBaseId',
      label: 'Üs',
      type: 'select',
      numeric: true,
      options: (bases ?? []).map((b) => ({ value: String(b.id), label: `${b.name} (${b.icaoCode})` })),
    },
  ]
  return (
    <CrudSection<Squadron>
      resource="squadron"
      itemLabel="Filo"
      api={squadronsApi}
      columns={SQUADRON_COLUMNS}
      fields={fields}
      pageErrors={pageErrors}
      emptyMessage="Kayıtlı filo yok"
      describe={(s) => s.name}
    />
  )
}

// --- Uçaklar ---
const AIRCRAFT_COLUMNS: Column<Aircraft>[] = [
  { header: 'Kuyruk no', render: (a) => a.tailNumber, className: 'num font-semibold' },
  { header: 'Tip', render: (a) => a.aircraftTypeName },
  { header: 'Filo', render: (a) => a.squadronName },
  { header: 'Üs', render: (a) => a.airBaseName },
]

function AircraftTab({ pageErrors }: { pageErrors: FormErrors }) {
  const { data: types } = useApiData(aircraftTypesApi.list)
  const { data: squadrons } = useApiData(squadronsApi.list)
  const fields: FieldDef[] = [
    { name: 'tailNumber', label: 'Kuyruk no', type: 'text' },
    {
      name: 'aircraftTypeId',
      label: 'Uçak tipi',
      type: 'select',
      numeric: true,
      options: (types ?? []).map((t) => ({ value: String(t.id), label: t.name })),
    },
    {
      name: 'squadronId',
      label: 'Filo',
      type: 'select',
      numeric: true,
      options: (squadrons ?? []).map((s) => ({ value: String(s.id), label: `${s.name}, ${s.airBaseName}` })),
    },
  ]
  return (
    <CrudSection<Aircraft>
      resource="aircraft"
      itemLabel="Uçak"
      api={aircraftApi}
      columns={AIRCRAFT_COLUMNS}
      fields={fields}
      pageErrors={pageErrors}
      emptyMessage="Kayıtlı uçak yok"
      describe={(a) => a.tailNumber}
    />
  )
}
