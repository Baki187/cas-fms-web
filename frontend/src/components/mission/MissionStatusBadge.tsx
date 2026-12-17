import StatusBadge from '../StatusBadge'
import { MISSION_STATUS_LABELS, MISSION_STATUS_TONES } from '../../types/mission'
import type { MissionStatus } from '../../types/mission'

/** Görev durumu rozeti. Varsayılan testid "mission-status"; listelerde "mission-status-{id}". */
export default function MissionStatusBadge({ status, testId = 'mission-status' }: { status: MissionStatus; testId?: string }) {
  return (
    <span data-status={status} className="inline-block">
      <StatusBadge label={MISSION_STATUS_LABELS[status]} tone={MISSION_STATUS_TONES[status]} testId={testId} />
    </span>
  )
}
