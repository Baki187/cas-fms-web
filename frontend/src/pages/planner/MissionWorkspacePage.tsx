import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { errorMessage, errorMessageWithFields } from '../../api/client'
import { catalogApi, plannerApi } from '../../api/missions'
import ErrorBanner from '../../components/ErrorBanner'
import LoadingScreen from '../../components/LoadingScreen'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import { useToast } from '../../context/ToastContext'
import { EDITABLE_STATUSES } from '../../types/mission'
import type { AircraftTypeDetail, Calculation, CalculationSummary, MissionDetail, Review } from '../../types/mission'
import CalcTab from './tabs/CalcTab'
import GeneralTab from './tabs/GeneralTab'
import LoadoutTab from './tabs/LoadoutTab'
import RouteTab from './tabs/RouteTab'
import SubmitTab from './tabs/SubmitTab'
import type { Catalog } from './tabs/types'

type TabKey = 'general' | 'loadout' | 'route' | 'calc' | 'submit'

const TABS: { key: TabKey; label: string }[] = [
  { key: 'general', label: 'Genel' },
  { key: 'loadout', label: 'Yükleme' },
  { key: 'route', label: 'Rota ve Kısıtlı Bölgeler' },
  { key: 'calc', label: 'Hesap' },
  { key: 'submit', label: 'Gönder' },
]

const EDIT_TABS: TabKey[] = ['general', 'loadout', 'route']

/** /planner/missions/{id} — Görev çalışma alanı. Sekmeler hep bağlı kalır; geçişte kaydedilmemiş taslak kaybolmaz. */
export default function MissionWorkspacePage() {
  const { id } = useParams()
  const missionId = Number(id)
  const showToast = useToast()

  const [mission, setMission] = useState<MissionDetail | null>(null)
  const [catalog, setCatalog] = useState<Catalog | null>(null)
  const [typeDetail, setTypeDetail] = useState<AircraftTypeDetail | null>(null)
  const [history, setHistory] = useState<CalculationSummary[] | null>(null)
  const [latest, setLatest] = useState<Calculation | null>(null)
  const [reviews, setReviews] = useState<Review[] | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [tab, setTab] = useState<TabKey>('general')
  const [dirty, setDirty] = useState<Record<TabKey, boolean>>({
    general: false,
    loadout: false,
    route: false,
    calc: false,
    submit: false,
  })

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
        <Link to="/planner/missions" data-testid="mission-back" className="text-sm text-accent hover:underline">
          ← Görevlerim
        </Link>
      </section>
    )
  }
  if (!mission || !catalog) {
    return <LoadingScreen />
  }

  const readOnly = !EDITABLE_STATUSES.includes(mission.status)
  const lastRevision = reviews?.find((r) => r.decision === 'REVISION')
  const hasUnsaved = EDIT_TABS.some((key) => dirty[key])
  const tabProps = { mission, readOnly, onSaved, onError, clearError }

  return (
    <section>
      <Link to="/planner/missions" data-testid="mission-back" className="text-xs uppercase tracking-wider text-muted hover:text-accent">
        ← Görevlerim
      </Link>
      <div className="mb-4 mt-1 flex flex-wrap items-center gap-4">
        <h1 data-testid="page-title" className="font-mono text-xl font-bold uppercase tracking-widest text-accent">
          {mission.name}
        </h1>
        <MissionStatusBadge status={mission.status} />
      </div>

      {readOnly && (
        <div data-testid="mission-readonly-banner" className="mb-4 border border-line bg-panel px-4 py-2 text-sm text-muted">
          Bu görev {mission.status === 'APPROVED' ? 'onaylandı' : 'incelemede'}; değiştirilemez.
        </div>
      )}
      {mission.status === 'REVISION_REQUESTED' && lastRevision && (
        <div data-testid="mission-revision-note" className="mb-4 border border-warn bg-warn/10 px-4 py-2 text-sm text-warn">
          <span className="font-bold">Pilotun revizyon notu ({lastRevision.pilotRank} {lastRevision.pilotName}):</span>{' '}
          {lastRevision.note}
        </div>
      )}

      <ErrorBanner message={error} onClose={clearError} />

      <div role="tablist" className="mb-5 flex flex-wrap border-b border-line">
        {TABS.map((t) => (
          <button
            key={t.key}
            type="button"
            role="tab"
            aria-selected={tab === t.key}
            data-testid={`mission-tab-${t.key}`}
            onClick={() => setTab(t.key)}
            className={`-mb-px border-b-2 px-4 py-2 font-mono text-xs font-bold uppercase tracking-widest ${
              tab === t.key ? 'border-accent text-accent' : 'border-transparent text-muted hover:text-fg'
            }`}
          >
            {t.label}
            {dirty[t.key] && (
              <span data-testid={`mission-tab-${t.key}-dirty`} title="Kaydedilmemiş değişiklik" className="ml-2 text-warn">
                ●
              </span>
            )}
          </button>
        ))}
      </div>

      <div hidden={tab !== 'general'}>
        <GeneralTab {...tabProps} catalog={catalog} onDirtyChange={dirtyHandlers.general} />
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
        />
      </div>
    </section>
  )
}
