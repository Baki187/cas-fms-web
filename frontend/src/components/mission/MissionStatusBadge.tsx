import { CircleCheck, Clock, MessageSquareWarning, PencilLine } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import StatusBadge from '../StatusBadge'
import { useAuth } from '../../context/AuthContext'
import { missionStatusTone, MISSION_STATUS_LABELS } from '../../types/mission'
import type { MissionStatus } from '../../types/mission'

const ICONS: Record<MissionStatus, LucideIcon> = {
  DRAFT: PencilLine,
  PENDING_REVIEW: Clock,
  APPROVED: CircleCheck,
  REVISION_REQUESTED: MessageSquareWarning,
}

/** Görev durumu rozeti. Varsayılan testid "mission-status"; listelerde "mission-status-{id}". */
export default function MissionStatusBadge({ status, testId = 'mission-status' }: { status: MissionStatus; testId?: string }) {
  const { user } = useAuth()
  return (
    <span data-status={status} className="inline-flex">
      <StatusBadge
        label={MISSION_STATUS_LABELS[status]}
        tone={missionStatusTone(status, user?.role === 'PILOT')}
        icon={ICONS[status]}
        testId={testId}
      />
    </span>
  )
}
