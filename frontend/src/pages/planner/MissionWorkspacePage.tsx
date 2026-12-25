import { useCallback, useEffect, useMemo, useState } from 'react'
import { useLocation, useParams, useSearchParams } from 'react-router-dom'
import { errorMessage, errorMessageWithFields } from '../../api/client'
import { catalogApi, plannerApi } from '../../api/missions'
import ErrorBanner from '../../components/ErrorBanner'
import LoadingScreen from '../../components/LoadingScreen'
import BackLink from '../../components/mission/BackLink'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import { PageTitle } from '../../components/Page'
import UnsavedChangesGuard from '../../components/UnsavedChangesGuard'
import Notice from '../../components/ui/Notice'
import Tabs from '../../components/ui/Tabs'
import { useBreadcrumb } from '../../context/BreadcrumbContext'
import { useToast } from '../../context/ToastContext'
import { EDITABLE_STATUSES } from '../../types/mission'
import type { AircraftTypeDetail, Calculation, CalculationSummary, MissionDetail, Review } from '../../types/mission'
import CalcTab from './tabs/CalcTab'
import GeneralTab from './tabs/GeneralTab'
import LoadoutTab from './tabs/LoadoutTab'
import RouteTab from './tabs/RouteTab'
import SubmitTab from './tabs/SubmitTab'
import type { Catalog } from './tabs/types'
import { isNotAfter } from '../../utils/format'

type TabKey = 'general' | 'loadout' | 'route' | 'calc' | 'submit'

const TABS: { key: TabKey; label: string }[] = [
  { key: 'general', label: 'Genel' },
  { key: 'loadout', label: 'Yükleme' },
  { key: 'route', label: 'Rota ve kısıtlı bölgeler' },
  { key: 'calc', label: 'Hesap' },
  { key: 'submit', label: 'Gönder' },
]

const EDIT_TABS: TabKey[] = ['general', 'loadout', 'route']

/** /planner/missions/{id} — Görev çalışma alanı. Sekmeler hep bağlı kalır; geçişte kaydedilmemiş taslak kaybolmaz. */
export default function MissionWorkspacePage() {
  const { id } = useParams()
  const { key } = useLocation()
  // Bildirimden (aynı veya başka) bir göreve geçilince ekran baştan kurulur: eski görevin taslağı taşınmaz, durum güncel gelir
  return <MissionWorkspace key={key} missionId={Number(id)} />
}

function MissionWorkspace({ missionId }: { missionId: number }) {
  const showToast = useToast()

  const [mission, setMission] = useState<MissionDetail | null>(null)
  const [catalog, setCatalog] = useState<Catalog | null>(null)
  const [typeDetail, setTypeDetail] = useState<AircraftTypeDetail | null>(null)
  const [history, setHistory] = useState<CalculationSummary[] | null>(null)
  const [latest, setLatest] = useState<Calculation | null>(null)
  const [reviews, setReviews] = useState<Review[] | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  // Açılış sekmesi adresten gelebilir (ör. Hesap geçmişi → ?tab=calc)
  const [searchParams] = useSearchParams()
  const [tab, setTab] = useState<TabKey>(() => TABS.find((t) => t.key === searchParams.get('tab'))?.key ?? 'general')
  const [dirty, setDirty] = useState<Record<TabKey, boolean>>({
    general: false,
    loadout: false,
    route: false,
    calc: false,
    submit: false,
  })

  useBreadcrumb(mission?.name, mission ? TABS.find((t) => t.key === tab)?.label : undefined)

  const loadHistory = useCallback(async () => {
    const list = await plannerApi.calculations(missionId)
    setHistory(list)
    // Hesap yoksa /latest 404 döner; gereksiz hata isteği atılmasın diye önce geçmişe bakılır
    setLatest(list.length > 0 ? await plannerApi.latestCalculation(missionId) : null)
  }, [missionId])

  const loadReviews = useCallback(async () => setReviews(await plannerApi.reviews(missionId)), [missionId])

  useEffect(() => {
    Promise.all([
      plannerApi.get(missionId),
      catalogApi.aircraft(),
      catalogApi.pilots(),
      catalogApi.airBases(),
      catalogApi.threatTypes(),
    ])
      .then(([m, aircraft, pilots, airBases, threatTypes]) => {
        setMission(m)
        setCatalog({ aircraft, pilots, airBases, threatTypes })
      })
      .catch((e) => setLoadError(errorMessage(e)))
    loadHistory().catch((e) => setError(errorMessage(e)))
    loadReviews().catch((e) => setError(errorMessage(e)))
  }, [missionId, loadHistory, loadReviews])

  // Uçak tipi değişince istasyonlar ve uyumlu yükler yeniden alınır
  const typeId = mission?.aircraft?.aircraftTypeId ?? null
  useEffect(() => {
    setTypeDetail(null)
    if (typeId == null) return
    catalogApi.aircraftType(typeId).then(setTypeDetail, (e) => setError(errorMessage(e)))
  }, [typeId])

  const dirtyHandlers = useMemo(
    () =>
      Object.fromEntries(
        EDIT_TABS.map((key) => [key, (value: boolean) => setDirty((prev) => (prev[key] === value ? prev : { ...prev, [key]: value }))]),
      ) as Record<TabKey, (value: boolean) => void>,
    [],
  )

  const onSaved = useCallback(
    (updated: MissionDetail, toast: string) => {
      setMission(updated)
      if (toast) showToast(toast)
    },
    [showToast],
  )
  const onError = useCallback((e: unknown) => setError(errorMessageWithFields(e)), [])
  const clearError = useCallback(() => setError(null), [])

  async function calculate() {
    setError(null)
    try {
      const result = await plannerApi.calculate(missionId)
      setLatest(result)
      setHistory(await plannerApi.calculations(missionId))
      showToast(result.feasible ? 'Hesap tamamlandı: UYGUN' : 'Hesap tamamlandı: UYGUN DEĞİL')
    } catch (e) {
      setError(errorMessageWithFields(e))
    }
  }

  async function submit() {
    setError(null)
    try {
      setMission(await plannerApi.submit(missionId))
      showToast('Görev pilota gönderildi')
      await loadReviews()
    } catch (e) {
      setError(errorMessageWithFields(e))
    }
  }

  if (loadError) {
    return (
      <section>
        <ErrorBanner message={loadError} />
        <BackLink to="/planner/missions" testId="mission-back" />
      </section>
    )
  }
  if (!mission || !catalog) {
    return <LoadingScreen />
  }

  const readOnly = !EDITABLE_STATUSES.includes(mission.status)
  const lastRevision = reviews?.find((r) => r.decision === 'REVISION')
  const hasUnsaved = EDIT_TABS.some((key) => dirty[key])
  // Görev son hesaptan sonra değiştiyse sonuç geçerli sayılmaz (REQ-FLOW-01 ile aynı kural)
  const stale = latest != null && !isNotAfter(mission.updatedAt, latest.calculatedAt)
  const tabProps = { mission, readOnly, onSaved, onError, clearError }

  return (
    <section>
      <UnsavedChangesGuard when={hasUnsaved} />
      <BackLink to="/planner/missions" testId="mission-back" />
      <div className="mt-1 mb-4 flex flex-wrap items-center gap-x-4 gap-y-2">
        <PageTitle>{mission.name}</PageTitle>
        <MissionStatusBadge status={mission.status} />
      </div>

      {readOnly && (
        <Notice tone="info" testId="mission-readonly-banner" className="mb-4">
          Bu görev {mission.status === 'APPROVED' ? 'onaylandı' : 'incelemede'}; değiştirilemez.
        </Notice>
      )}
      {mission.status === 'REVISION_REQUESTED' && lastRevision && (
        <Notice tone="warn" testId="mission-revision-note" className="mb-4">
          <span className="font-semibold">Pilotun revizyon notu ({lastRevision.pilotRank} {lastRevision.pilotName}):</span>{' '}
          {lastRevision.note}
        </Notice>
      )}

      <ErrorBanner message={error} onClose={clearError} />

      <Tabs prefix="mission-tab" label="Görev bölümleri" tabs={TABS} selected={tab} dirty={dirty} onSelect={setTab} />

      <div hidden={tab !== 'general'}>
        <GeneralTab
          {...tabProps}
          catalog={catalog}
          typeDetail={typeDetail}
          latest={latest}
          stale={stale}
          onDirtyChange={dirtyHandlers.general}
        />
      </div>
      <div hidden={tab !== 'loadout'}>
        {/* Uçak tipi değişince taslak sıfırlanır: istasyonlar tipe özgüdür */}
        <LoadoutTab key={typeId ?? 'none'} {...tabProps} typeDetail={typeDetail} active={tab === 'loadout'} onDirtyChange={dirtyHandlers.loadout} />
      </div>
      <div hidden={tab !== 'route'}>
        <RouteTab {...tabProps} catalog={catalog} latest={latest} active={tab === 'route'} onDirtyChange={dirtyHandlers.route} />
      </div>
      <div hidden={tab !== 'calc'}>
        <CalcTab
          latest={latest}
          history={history}
          internalFuelLb={typeDetail?.aircraftType.internalFuelLb ?? null}
          readOnly={readOnly}
          hasUnsaved={hasUnsaved}
          stale={stale}
          onCalculate={calculate}
        />
      </div>
      <div hidden={tab !== 'submit'}>
        <SubmitTab
          mission={mission}
          latest={latest}
          pilots={catalog.pilots}
          reviews={reviews}
          hasUnsaved={hasUnsaved}
          onSubmit={submit}
          onGoTo={setTab}
        />
      </div>
    </section>
  )
}
