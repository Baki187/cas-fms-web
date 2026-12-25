import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { catalogApi, plannerApi } from '../../api/missions'
import ConfirmDialog from '../../components/ConfirmDialog'
import DataTable from '../../components/DataTable'
import type { Column } from '../../components/DataTable'
import FormFields, { emptyValues, toRequestBody } from '../../components/FormFields'
import type { FieldDef, FormValues } from '../../components/FormFields'
import FormModal from '../../components/FormModal'
import Page, { PageActions } from '../../components/Page'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import Button from '../../components/ui/Button'
import { useToast } from '../../context/ToastContext'
import { useApiData } from '../../hooks/useApiData'
import { useFormErrors } from '../../hooks/useFormErrors'
import { EDITABLE_STATUSES } from '../../types/mission'
import type { MissionSummary } from '../../types/mission'
import { formatDateTime } from '../../utils/format'

/** Liste satırı: özet + istemci tarafında birleştirilen uçak tipi ve son hesap kararı. */
interface MissionRow extends MissionSummary {
  aircraftTypeName: string | null
  /** true: UYGUN, false: UYGUN DEĞİL, null: hesap yok */
  lastFeasible: boolean | null
}

const CREATE_FIELDS: FieldDef[] = [
  { name: 'name', label: 'Görev adı', type: 'text' },
  { name: 'loiterMinutes', label: 'Bekleme süresi', type: 'number', unit: 'dk', hint: '0–240' },
]

/**
 * Özet yanıtta uçak tipi ve son hesap yok: tip katalogdaki uçaklardan (kuyruk no ile),
 * son hesap her görevin hesap geçmişinden (ilk satır = en yeni) tamamlanır.
 */
async function loadMissions(): Promise<MissionRow[]> {
  const [missions, aircraft] = await Promise.all([plannerApi.list(), catalogApi.aircraft()])
  const typeByTail = new Map(aircraft.map((a) => [a.tailNumber, a.aircraftTypeName]))
  const histories = await Promise.all(missions.map((m) => plannerApi.calculations(m.id)))
  return missions.map((m, i) => ({
    ...m,
    aircraftTypeName: m.aircraftTailNumber ? (typeByTail.get(m.aircraftTailNumber) ?? null) : null,
    lastFeasible: histories[i].length > 0 ? histories[i][0].feasible : null,
  }))
}

const COLUMNS: Column<MissionRow>[] = [
  { header: 'Görev adı', render: (m) => m.name, className: 'font-semibold' },
  {
    header: 'Uçak',
    render: (m) =>
      m.aircraftTailNumber ? (
        <span>
          <span className="num font-semibold">{m.aircraftTailNumber}</span>
          {m.aircraftTypeName && <span className="ml-2 text-muted">{m.aircraftTypeName}</span>}
        </span>
      ) : (
        <span className="text-muted">—</span>
      ),
  },
  { header: 'Pilot', render: (m) => m.pilotName ?? <span className="text-muted">—</span> },
  { header: 'Durum', render: (m) => <MissionStatusBadge status={m.status} testId={`mission-status-${m.id}`} /> },
  {
    header: 'Son hesap',
    render: (m) => (
      <span
        data-testid={`mission-last-calc-${m.id}`}
        className={`font-display font-semibold whitespace-nowrap ${m.lastFeasible == null ? 'text-muted' : m.lastFeasible ? 'text-ok' : 'text-danger'}`}
      >
        {m.lastFeasible == null ? '—' : m.lastFeasible ? 'UYGUN' : 'UYGUN DEĞİL'}
      </span>
    ),
  },
  { header: 'Son güncelleme', render: (m) => formatDateTime(m.updatedAt), className: 'num whitespace-nowrap' },
]

/** /planner/missions — Görevlerim (REQ-MSN-01). */
export default function MissionListPage() {
  const navigate = useNavigate()
  const showToast = useToast()
  const pageErrors = useFormErrors()
  const loader = useCallback(loadMissions, [])
  const { data, loading, error, reload } = useApiData(loader)

  const formErrors = useFormErrors()
  const [creating, setCreating] = useState(false)
  const [values, setValues] = useState<FormValues>({})
  const [submitting, setSubmitting] = useState(false)
  const [deleting, setDeleting] = useState<MissionRow | null>(null)
  const [deleteBusy, setDeleteBusy] = useState(false)

  function openCreate() {
    pageErrors.clear()
    formErrors.clear()
    setValues({ ...emptyValues(CREATE_FIELDS), loiterMinutes: '0' })
    setCreating(true)
  }

  async function handleCreate() {
    setSubmitting(true)
    formErrors.clear()
    try {
      const created = await plannerApi.create(toRequestBody(CREATE_FIELDS, values))
      showToast('Görev oluşturuldu')
      navigate(`/planner/missions/${created.id}`)
    } catch (e) {
      formErrors.setFromError(e)
      setSubmitting(false)
    }
  }

  async function handleDelete() {
    if (!deleting) return
    setDeleteBusy(true)
    try {
      await plannerApi.remove(deleting.id)
      pageErrors.clear()
      showToast('Görev silindi')
      await reload()
    } catch (e) {
      pageErrors.setFromError(e)
    } finally {
      setDeleteBusy(false)
      setDeleting(null)
    }
  }

  return (
    <Page title="Görevlerim" error={pageErrors.message ?? error} onDismissError={pageErrors.clear}>
      <PageActions>
        <Button variant="primary" size="lg" icon={Plus} data-testid="mission-add-button" onClick={openCreate}>
          Yeni görev
        </Button>
      </PageActions>

      <DataTable
        resource="mission"
        columns={COLUMNS}
        rows={data}
        loading={loading}
        emptyMessage="Henüz görev yok. İlk görevinizi oluşturun."
        emptyAction={
          <Button icon={Plus} data-testid="mission-empty-action" onClick={openCreate}>
            Yeni görev
          </Button>
        }
        onRowClick={(m) => navigate(`/planner/missions/${m.id}`)}
        actions={(m) =>
          EDITABLE_STATUSES.includes(m.status) ? (
            <Button variant="danger" data-testid={`mission-delete-${m.id}`} onClick={() => setDeleting(m)}>
              Sil
            </Button>
          ) : null
        }
      />

      {creating && (
        <FormModal
          title="Yeni görev"
          resource="mission"
          error={formErrors.message}
          submitting={submitting}
          submitLabel="Oluştur"
          onSubmit={handleCreate}
          onClose={() => setCreating(false)}
        >
          <FormFields
            resource="mission"
            fields={CREATE_FIELDS}
            values={values}
            errors={formErrors.fieldErrors}
            onChange={(name, value) => setValues((prev) => ({ ...prev, [name]: value }))}
          />
        </FormModal>
      )}

      {deleting && (
        <ConfirmDialog
          title="Görevi sil"
          message={`"${deleting.name}" silinsin mi? Yükleme, rota ve hesap geçmişi de silinir. Bu işlem geri alınamaz.`}
          confirmLabel="Sil"
          busy={deleteBusy}
          onConfirm={handleDelete}
          onCancel={() => setDeleting(null)}
        />
      )}
    </Page>
  )
}
