import { useCallback, useEffect, useState } from 'react'
import { useLocation, useParams } from 'react-router-dom'
import { ChevronDown, ChevronUp, Download } from 'lucide-react'
import { errorMessage, errorMessageWithFields } from '../../api/client'
import { catalogApi, pilotApi } from '../../api/missions'
import ConfirmDialog from '../../components/ConfirmDialog'
import DataTable from '../../components/DataTable'
import type { Column } from '../../components/DataTable'
import ErrorBanner from '../../components/ErrorBanner'
import LazyHangar from '../../components/hangar/LazyHangar'
import { toHangarStations } from '../../components/hangar/stations'
import LoadingScreen from '../../components/LoadingScreen'
import LazyMissionMap from '../../components/map/LazyMissionMap'
import { routeProps } from '../../components/map/types'
import BackLink from '../../components/mission/BackLink'
import FuelStrip from '../../components/mission/FuelStrip'
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import ReviewHistory from '../../components/mission/ReviewHistory'
import Verdict from '../../components/mission/Verdict'
import WeatherPanel from '../../components/mission/WeatherPanel'
import { PageTitle } from '../../components/Page'
import ActionBar from '../../components/ui/ActionBar'
import Button from '../../components/ui/Button'
import Notice from '../../components/ui/Notice'
import Panel from '../../components/ui/Panel'
import Readout from '../../components/ui/Readout'
import { fieldClass, labelClass, linkButtonClass } from '../../components/ui/styles'
import { useBreadcrumb } from '../../context/BreadcrumbContext'
import { useToast } from '../../context/ToastContext'
import { WAYPOINT_TYPE_LABELS } from '../../types/mission'
import type { AircraftTypeDetail, LoadoutItem, PilotMissionDetail, ThreatSiteItem, WaypointItem } from '../../types/mission'
import { formatCoord, formatDrag, formatInteger, formatLb, formatNm, formatOneDecimal } from '../../utils/format'

const MIN_NOTE_LENGTH = 10
const MAX_NOTE_LENGTH = 500

const ROUTE_COLUMNS: Column<WaypointItem & { id: number }>[] = [
  { header: 'Sıra', render: (w) => w.sequenceNo, numeric: true },
  { header: 'Tip', render: (w) => WAYPOINT_TYPE_LABELS[w.type] },
  { header: 'Enlem (°)', render: (w) => formatCoord(w.latitude), numeric: true },
  { header: 'Boylam (°)', render: (w) => formatCoord(w.longitude), numeric: true },
]

const LOADOUT_COLUMNS: Column<LoadoutItem & { id: number }>[] = [
  { header: 'İstasyon', render: (l) => l.stationNo, numeric: true },
  { header: 'Harici yük', render: (l) => l.munitionName },
  { header: 'Ağırlık (lb)', render: (l) => formatInteger(l.weightLb), numeric: true },
  { header: 'Drag index', render: (l) => formatDrag(l.dragIndex), numeric: true },
]

const ZONE_COLUMNS: Column<ThreatSiteItem & { n: number }>[] = [
  { header: 'No', render: (z) => z.n, numeric: true },
  { header: 'Tip', render: (z) => z.threatTypeName },
  { header: 'Yarıçap (NM)', render: (z) => formatOneDecimal(z.engagementRadiusNm), numeric: true },
  { header: 'Enlem (°)', render: (z) => formatCoord(z.latitude), numeric: true },
  { header: 'Boylam (°)', render: (z) => formatCoord(z.longitude), numeric: true },
]

/**
 * /pilot/missions/{id} — TEK EKRAN görev detayı (REQ-FLOW-02, REQ-FLOW-03, REQ-FLOW-05, REQ-KNEE-01).
 * Karar butonları sayfanın altında sabittir: pilot onaylamadan önce rota, bölge ve hava bilgisini görür. Butonlar en az 48 px.
 */
export default function PilotMissionDetailPage() {
  const { id } = useParams()
  const { key } = useLocation()
  // Bildirimden (aynı veya başka) bir göreve geçilince ekran baştan kurulur: eski görevin taslağı taşınmaz, durum güncel gelir
  return <PilotMissionDetail key={key} missionId={Number(id)} />
}

function PilotMissionDetail({ missionId }: { missionId: number }) {
  const showToast = useToast()
  const [detail, setDetail] = useState<PilotMissionDetail | null>(null)
  useBreadcrumb(detail?.mission.name)
  const [typeDetail, setTypeDetail] = useState<AircraftTypeDetail | null>(null)
  const [showHangar, setShowHangar] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [confirmApprove, setConfirmApprove] = useState(false)
  const [revising, setRevising] = useState(false)
  const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    const result = await pilotApi.get(missionId)
    setDetail(result)
    const typeId = result.mission.aircraft?.aircraftTypeId
    if (typeId != null) {
      setTypeDetail(await catalogApi.aircraftType(typeId))
    }
  }, [missionId])

  useEffect(() => {
    load().catch((e) => setLoadError(errorMessage(e)))
  }, [load])

  async function review(decision: 'APPROVE' | 'REVISION') {
    setBusy(true)
    setError(null)
    try {
      await pilotApi.review(missionId, decision, decision === 'REVISION' ? note : null)
      showToast(decision === 'APPROVE' ? 'Görev onaylandı' : 'Revizyon talebi gönderildi')
      setRevising(false)
      setNote('')
      await load()
    } catch (e) {
      setError(errorMessageWithFields(e))
    } finally {
      setBusy(false)
      setConfirmApprove(false)
    }
  }

  if (loadError) {
    return (
      <section>
        <ErrorBanner message={loadError} />
        <BackLink to="/pilot/missions" testId="pilot-back" />
      </section>
    )
  }
  if (!detail) return <LoadingScreen />

  const { mission, latestCalculation: calc, reviews } = detail
  const noteLength = note.trim().length
  const internalFuelLb = typeDetail?.aircraftType.internalFuelLb ?? null

  return (
    <section>
      <BackLink to="/pilot/missions" testId="pilot-back" />
      <div className="mt-1 mb-4 flex flex-wrap items-end justify-between gap-x-8 gap-y-2">
        <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
          <PageTitle>{mission.name}</PageTitle>
          <MissionStatusBadge status={mission.status} />
        </div>
        <div className="flex flex-wrap gap-x-6 gap-y-1 text-muted">
          <p data-testid="pilot-aircraft">
            Uçak: <span className="num font-semibold text-fg">{mission.aircraft?.tailNumber ?? '—'}</span>
            {mission.aircraft && <span className="text-fg">, {mission.aircraft.aircraftTypeName}</span>}
          </p>
          <p>
            Planlamacı: <span className="text-fg">{mission.plannerName}</span>
          </p>
          <p data-testid="pilot-loiter">
            Bekleme süresi: <span className="num font-semibold text-fg">{mission.loiterMinutes} dk</span>
          </p>
          {calc && (
            <p>
              Rota uzunluğu: <span className="num font-semibold text-fg">{formatNm(calc.routeLengthNm)}</span>
            </p>
          )}
        </div>
      </div>

      <ErrorBanner message={error} onClose={() => setError(null)} />

      <div className="space-y-4">
        {/* Karar ve yakıt eşikleri: ekrandaki en büyük yazı */}
        <section data-testid="pilot-fuel" aria-label="Yakıt eşikleri" className="rounded-panel border border-line bg-panel p-4">
          <div className="mb-3 flex flex-wrap items-stretch gap-2">
            {calc && <Verdict testId="pilot-calc-result" feasible={calc.feasible} />}
            <dl className="grid flex-1 grid-cols-2 gap-2 xl:grid-cols-4">
              <Readout size="lg" label="BINGO" testId="pilot-bingo" value={formatLb(calc?.bingoFuelLb)} tone="text-ok" />
              <Readout size="lg" label="JOKER" testId="pilot-joker" value={formatLb(calc?.jokerFuelLb)} tone="text-ok" />
              <Readout label="Gerekli yakıt" testId="pilot-required-fuel" value={formatLb(calc?.requiredFuelLb)} />
              <Readout label="İç yakıt kapasitesi" testId="pilot-internal-fuel" value={formatLb(internalFuelLb)} />
            </dl>
          </div>
          {calc && (
            <FuelStrip
              testId="pilot-fuel-bar"
              requiredLb={calc.requiredFuelLb}
              bingoLb={calc.bingoFuelLb}
              jokerLb={calc.jokerFuelLb}
              capacityLb={internalFuelLb}
            />
          )}
        </section>

        {calc && (
          <ul data-testid="pilot-warnings" className="space-y-2 empty:hidden">
            {calc.warnings.map((w) => (
              <Notice key={w} tone="warn" as="li">
                {w}
              </Notice>
            ))}
          </ul>
        )}

        <div className="grid gap-4 xl:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
          <div className="min-w-0 space-y-4">
            {/* Harita: salt-okunur (REQ-FLOW-05, REQ-ROUTE-04) */}
            <LazyMissionMap
              testId="pilot-map"
              className="h-[56vh] min-h-96"
              waypoints={mission.waypoints.map((w) => ({ type: w.type, lat: w.latitude, lon: w.longitude }))}
              zones={mission.threatSites.map((z) => ({ lat: z.latitude, lon: z.longitude, name: z.threatTypeName, radiusNm: z.engagementRadiusNm }))}
              {...routeProps(calc, mission.updatedAt, false)}
            />
            {calc && (
              <Panel title="Hava durumu">
                <WeatherPanel weather={calc.weather} prefix="pilot" />
              </Panel>
            )}
          </div>

          <div className="min-w-0 space-y-4">
            <Panel title="Rota" flush>
              <DataTable
                resource="pilot-route"
                columns={ROUTE_COLUMNS}
                rows={mission.waypoints.map((w) => ({ ...w, id: w.sequenceNo }))}
                emptyMessage="Rota noktası yok"
                framed={false}
              />
            </Panel>
            <Panel title="Kısıtlı bölgeler" flush>
              <DataTable
                resource="pilot-zone"
                columns={ZONE_COLUMNS}
                rows={mission.threatSites.map((z, i) => ({ ...z, n: i + 1, id: i + 1 }))}
                emptyMessage="Kısıtlı bölge yok"
                framed={false}
              />
            </Panel>
            <Panel title="Yükleme" flush>
              <DataTable
                resource="pilot-loadout"
                columns={LOADOUT_COLUMNS}
                rows={mission.loadouts.map((l) => ({ ...l, id: l.stationNo }))}
                emptyMessage="Yükleme yok"
                framed={false}
              />
            </Panel>
          </div>
        </div>

        <Panel title="İnceleme geçmişi" flush>
          <ReviewHistory reviews={reviews} />
        </Panel>

        {mission.aircraft && typeDetail && (
          <section data-testid="pilot-hangar" className="rounded-panel border border-line bg-panel">
            <button
              type="button"
              data-testid="pilot-hangar-toggle"
              aria-expanded={showHangar}
              onClick={() => setShowHangar((v) => !v)}
              className="flex min-h-12 w-full items-center justify-between px-4 font-display text-sub font-semibold hover:bg-inset"
            >
              Yükleme görünümü (3D)
              {showHangar ? <ChevronUp aria-hidden size={20} /> : <ChevronDown aria-hidden size={20} />}
            </button>
            {showHangar && (
              <div className="animate-open border-t border-line p-4">
                <LazyHangar
                  modelFile={typeDetail.aircraftType.modelFile}
                  tailNumber={mission.aircraft.tailNumber}
                  stations={toHangarStations(typeDetail, Object.fromEntries(mission.loadouts.map((l) => [l.hardpointId, l.munitionId])))}
                />
              </div>
            )}
          </section>
        )}
      </div>

      {mission.status === 'PENDING_REVIEW' && (
        <ActionBar testId="pilot-review-actions">
          {!revising ? (
            <div className="flex flex-wrap items-center justify-end gap-3">
              <h2 className="mr-auto font-display text-sub font-semibold">Kararınız</h2>
              <Button size="xl" data-testid="review-revision" disabled={busy} onClick={() => setRevising(true)}>
                Revizyon talep et
              </Button>
              <Button variant="primary" size="xl" data-testid="review-approve" disabled={busy} onClick={() => setConfirmApprove(true)}>
                Onayla
              </Button>
            </div>
          ) : (
            <div className="flex flex-wrap items-end gap-x-6 gap-y-3">
              <div className="min-w-80 flex-1">
                <label htmlFor="review-note" className={labelClass}>
                  Revizyon gerekçesi
                </label>
                <textarea
                  id="review-note"
                  data-testid="review-note"
                  rows={3}
                  maxLength={MAX_NOTE_LENGTH}
                  value={note}
                  autoFocus
                  onChange={(e) => setNote(e.target.value)}
                  className={`${fieldClass} block w-full px-3 py-2`}
                />
                <div className="num mt-1 flex justify-between text-small">
                  <span data-testid="review-note-counter" className={noteLength >= MIN_NOTE_LENGTH ? 'text-ok' : 'text-warn'}>
                    {noteLength} / en az {MIN_NOTE_LENGTH}
                  </span>
                  <span className="text-muted">en fazla {MAX_NOTE_LENGTH}</span>
                </div>
              </div>
              <div className="flex flex-wrap gap-3 pb-5">
                <Button
                  size="xl"
                  data-testid="review-cancel"
                  onClick={() => {
                    setRevising(false)
                    setNote('')
                  }}
                >
                  Vazgeç
                </Button>
                <Button
                  variant="primary"
                  size="xl"
                  data-testid="review-submit"
                  disabled={busy || noteLength < MIN_NOTE_LENGTH}
                  onClick={() => review('REVISION')}
                >
                  {busy ? 'Gönderiliyor…' : 'Revizyon talebini gönder'}
                </Button>
              </div>
            </div>
          )}
        </ActionBar>
      )}
      {mission.status === 'APPROVED' && (
        <ActionBar>
          <div className="flex justify-end">
            <a
              href={pilotApi.kneeboardUrl(mission.id)}
              download={`ucus-karti-${mission.id}.pdf`}
              data-testid="kneeboard-download"
              className={linkButtonClass('xl')}
            >
              <Download aria-hidden size={19} />
              Uçuş kartını indir (PDF)
            </a>
          </div>
        </ActionBar>
      )}

      {confirmApprove && (
        <ConfirmDialog
          title="Görevi onayla"
          message={`"${mission.name}" onaylansın mı? Onaylanan görev artık değiştirilemez.`}
          confirmLabel="Onayla"
          tone="primary"
          large
          busy={busy}
          onConfirm={() => review('APPROVE')}
          onCancel={() => setConfirmApprove(false)}
        />
      )}
    </section>
  )
}
