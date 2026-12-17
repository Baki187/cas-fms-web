import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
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
import MissionStatusBadge from '../../components/mission/MissionStatusBadge'
import Panel from '../../components/mission/Panel'
import ReviewHistory from '../../components/mission/ReviewHistory'
import WeatherPanel from '../../components/mission/WeatherPanel'
import { useToast } from '../../context/ToastContext'
import { WAYPOINT_TYPE_LABELS } from '../../types/mission'
import type { AircraftTypeDetail, LoadoutItem, PilotMissionDetail, ThreatSiteItem, WaypointItem } from '../../types/mission'
import { formatCoord, formatDrag, formatLb, formatNm } from '../../utils/format'

const MIN_NOTE_LENGTH = 10
const MAX_NOTE_LENGTH = 500

/** Pilot ekranı ilkesi: büyük, net, az tıklama → butonlar en az 48 px (min-h-12). */
const bigButton = 'min-h-12 border-2 px-6 font-mono text-sm font-bold uppercase tracking-widest disabled:cursor-not-allowed disabled:opacity-40'
const bigPrimary = `${bigButton} border-accent bg-accent/10 text-accent enabled:hover:bg-accent enabled:hover:text-bg`
const bigWarn = `${bigButton} border-warn bg-warn/10 text-warn enabled:hover:bg-warn enabled:hover:text-bg`
const bigSecondary = `${bigButton} border-line text-fg enabled:hover:border-fg`

const ROUTE_COLUMNS: Column<WaypointItem & { id: number }>[] = [
  { header: 'Sıra', render: (w) => w.sequenceNo, numeric: true },
  { header: 'Tip', render: (w) => WAYPOINT_TYPE_LABELS[w.type] },
  { header: 'Enlem (°)', render: (w) => formatCoord(w.latitude), numeric: true },
  { header: 'Boylam (°)', render: (w) => formatCoord(w.longitude), numeric: true },
]

const LOADOUT_COLUMNS: Column<LoadoutItem & { id: number }>[] = [
  { header: 'İstasyon', render: (l) => l.stationNo, numeric: true },
  { header: 'Harici yük', render: (l) => l.munitionName },
  { header: 'Ağırlık', render: (l) => formatLb(l.weightLb), numeric: true },
  { header: 'Drag index', render: (l) => formatDrag(l.dragIndex), numeric: true },
]

const ZONE_COLUMNS: Column<ThreatSiteItem & { n: number }>[] = [
  { header: '#', render: (z) => z.n, numeric: true },
  { header: 'Tip', render: (z) => z.threatTypeName },
  { header: 'Yarıçap', render: (z) => formatNm(z.engagementRadiusNm), numeric: true },
  { header: 'Merkez enlem (°)', render: (z) => formatCoord(z.latitude), numeric: true },
  { header: 'Merkez boylam (°)', render: (z) => formatCoord(z.longitude), numeric: true },
]

/** /pilot/missions/{id} — TEK EKRAN görev detayı (REQ-FLOW-02, REQ-FLOW-03, REQ-FLOW-05, REQ-KNEE-01). */
export default function PilotMissionDetailPage() {
  const { id } = useParams()
  const missionId = Number(id)
  const showToast = useToast()
  const [detail, setDetail] = useState<PilotMissionDetail | null>(null)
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
        <Link to="/pilot/missions" data-testid="pilot-back" className="text-sm text-accent hover:underline">
          ← Görevlerim
        </Link>
      </section>
    )
  }
  if (!detail) return <LoadingScreen />

  const { mission, latestCalculation: calc, reviews } = detail
  const noteLength = note.trim().length
  const internalFuelLb = typeDetail?.aircraftType.internalFuelLb ?? null

  return (
    <section className="space-y-5">
      <div>
        <Link to="/pilot/missions" data-testid="pilot-back" className="text-xs uppercase tracking-wider text-muted hover:text-accent">
          ← Görevlerim
        </Link>
        <div className="mt-1 flex flex-wrap items-center gap-4">
          <h1 data-testid="page-title" className="font-mono text-2xl font-bold uppercase tracking-widest text-accent">
            {mission.name}
          </h1>
          <MissionStatusBadge status={mission.status} />
        </div>
        <p data-testid="pilot-aircraft" className="mt-1 text-sm text-muted">
          Uçak:{' '}
          <span className="font-mono text-fg">{mission.aircraft?.tailNumber ?? '—'}</span>
          {mission.aircraft && <> — {mission.aircraft.aircraftTypeName}</>} · Planlamacı: {mission.plannerName}
        </p>
      </div>

      <ErrorBanner message={error} onClose={() => setError(null)} />

      {/* YAKIT EŞİKLERİ — en büyük yazı */}
      <section data-testid="pilot-fuel" className="border-2 border-accent bg-panel p-5">
        <h2 className="mb-3 font-mono text-sm font-bold uppercase tracking-widest text-accent">Yakıt Eşikleri</h2>
        <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <FuelValue label="BINGO" testId="pilot-bingo" value={formatLb(calc?.bingoFuelLb)} big />
          <FuelValue label="JOKER" testId="pilot-joker" value={formatLb(calc?.jokerFuelLb)} big />
          <FuelValue label="Gerekli yakıt" testId="pilot-required-fuel" value={formatLb(calc?.requiredFuelLb)} />
          <FuelValue label="İç yakıt kapasitesi" testId="pilot-internal-fuel" value={formatLb(internalFuelLb)} />
        </dl>
        {calc && (
          <p className="mt-3 text-sm text-muted">
            Rota uzunluğu <span className="font-mono text-fg">{formatNm(calc.routeLengthNm)}</span> · Son hesap:{' '}
            <span data-testid="pilot-calc-result" className={`font-mono font-bold ${calc.feasible ? 'text-accent' : 'text-danger'}`}>
              {calc.feasible ? 'UYGUN' : 'UYGUN DEĞİL'}
            </span>
          </p>
        )}
      </section>

      {/* Harita: salt-okunur (REQ-FLOW-05, REQ-ROUTE-04) */}
      <LazyMissionMap
        testId="pilot-map"
        className="h-[70vh] min-h-[28rem]"
        waypoints={mission.waypoints.map((w) => ({ type: w.type, lat: w.latitude, lon: w.longitude }))}
        zones={mission.threatSites.map((z) => ({ lat: z.latitude, lon: z.longitude, name: z.threatTypeName, radiusNm: z.engagementRadiusNm }))}
        {...routeProps(calc, mission.updatedAt, false)}
      />

      {/* Karar / indirme */}
      {mission.status === 'PENDING_REVIEW' && (
        <section data-testid="pilot-review-actions" className="border border-warn bg-panel p-5">
          <h2 className="mb-3 font-mono text-sm font-bold uppercase tracking-widest text-warn">Kararınız</h2>
          {!revising ? (
            <div className="flex flex-wrap gap-3">
              <button type="button" data-testid="review-approve" disabled={busy} onClick={() => setConfirmApprove(true)} className={bigPrimary}>
                Onayla
              </button>
              <button type="button" data-testid="review-revision" disabled={busy} onClick={() => setRevising(true)} className={bigWarn}>
                Revizyon Talep Et
              </button>
            </div>
          ) : (
            <div className="max-w-2xl">
              <label htmlFor="review-note" className="mb-1 block text-xs uppercase tracking-wider text-muted">
                Revizyon gerekçesi
              </label>
              <textarea
                id="review-note"
                data-testid="review-note"
                rows={4}
                maxLength={MAX_NOTE_LENGTH}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                className="w-full border border-line bg-bg px-3 py-2 text-base text-fg outline-none focus:border-warn"
              />
              <div className="mt-1 flex justify-between text-xs">
                <span
                  data-testid="review-note-counter"
                  className={`font-mono ${noteLength >= MIN_NOTE_LENGTH ? 'text-accent' : 'text-warn'}`}
                >
                  {noteLength} / en az {MIN_NOTE_LENGTH}
                </span>
                <span className="font-mono text-muted">en fazla {MAX_NOTE_LENGTH}</span>
              </div>
              <div className="mt-3 flex flex-wrap gap-3">
                <button
                  type="button"
                  data-testid="review-submit"
                  disabled={busy || noteLength < MIN_NOTE_LENGTH}
                  onClick={() => review('REVISION')}
                  className={bigWarn}
                >
                  {busy ? 'Gönderiliyor…' : 'Revizyon Talebini Gönder'}
                </button>
                <button
                  type="button"
                  data-testid="review-cancel"
                  onClick={() => {
                    setRevising(false)
                    setNote('')
                  }}
                  className={bigSecondary}
                >
                  Vazgeç
                </button>
              </div>
            </div>
          )}
        </section>
      )}
      {mission.status === 'APPROVED' && (
        <a
          href={pilotApi.kneeboardUrl(mission.id)}
          download={`ucus-karti-${mission.id}.pdf`}
          data-testid="kneeboard-download"
          className={`${bigPrimary} inline-flex items-center`}
        >
          Uçuş Kartını İndir (PDF)
        </a>
      )}

      <div className="grid gap-5 xl:grid-cols-2">
        <Panel title="Rota">
          <DataTable
            resource="pilot-route"
            columns={ROUTE_COLUMNS}
            rows={mission.waypoints.map((w) => ({ ...w, id: w.sequenceNo }))}
            emptyMessage="Rota noktası yok"
          />
        </Panel>
        <Panel title="Yükleme">
          <DataTable
            resource="pilot-loadout"
            columns={LOADOUT_COLUMNS}
            rows={mission.loadouts.map((l) => ({ ...l, id: l.stationNo }))}
            emptyMessage="Yükleme yok"
          />
        </Panel>
        <Panel title="Kısıtlı Bölgeler">
          <DataTable
            resource="pilot-zone"
            columns={ZONE_COLUMNS}
            rows={mission.threatSites.map((z, i) => ({ ...z, n: i + 1, id: i + 1 }))}
            emptyMessage="Kısıtlı bölge yok"
          />
        </Panel>
      </div>

      {mission.aircraft && typeDetail && (
        <section data-testid="pilot-hangar" className="border border-line bg-panel">
          <button
            type="button"
            data-testid="pilot-hangar-toggle"
            aria-expanded={showHangar}
            onClick={() => setShowHangar((v) => !v)}
            className="flex min-h-12 w-full items-center justify-between px-4 font-mono text-xs font-bold uppercase tracking-widest text-muted hover:text-accent"
          >
            Yükleme Görünümü
            <span aria-hidden>{showHangar ? '▲' : '▼'}</span>
          </button>
          {showHangar && (
            <div className="border-t border-line p-4">
              <LazyHangar
                modelFile={typeDetail.aircraftType.modelFile}
                tailNumber={mission.aircraft.tailNumber}
                stations={toHangarStations(typeDetail, Object.fromEntries(mission.loadouts.map((l) => [l.hardpointId, l.munitionId])))}
              />
            </div>
          )}
        </section>
      )}

      {calc && (
        <Panel title="Hava Durumu">
          <WeatherPanel weather={calc.weather} prefix="pilot" />
          <ul data-testid="pilot-warnings" className="mt-3 space-y-1 text-sm">
            {calc.warnings.map((w) => (
              <li key={w} className="border border-warn/60 bg-warn/10 px-3 py-2 text-warn">
                {w}
              </li>
            ))}
          </ul>
        </Panel>
      )}

      <div>
        <h2 className="mb-2 font-mono text-xs font-bold uppercase tracking-widest text-muted">İnceleme Geçmişi</h2>
        <ReviewHistory reviews={reviews} />
      </div>

      {confirmApprove && (
        <ConfirmDialog
          title="Görevi Onayla"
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

function FuelValue({ label, testId, value, big = false }: { label: string; testId: string; value: string; big?: boolean }) {
  return (
    <div className="border border-line bg-bg px-4 py-3">
      <dt className={`font-mono uppercase tracking-widest ${big ? 'text-sm font-bold text-accent' : 'text-xs text-muted'}`}>{label}</dt>
      <dd data-testid={testId} className={`font-mono font-bold ${big ? 'text-4xl text-accent' : 'text-2xl text-fg'}`}>
        {value}
      </dd>
    </div>
  )
}
