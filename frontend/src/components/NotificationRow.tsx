import { ChevronRight } from 'lucide-react'
import type { Notification } from '../types/notification'
import { formatDateTime } from '../utils/format'

interface NotificationRowProps {
  item: Notification
  testId: string
  onClick: () => void
}

/** Tek bildirim (zil listesi ve Bildirimler sayfası); tıklayınca okundu olur ve ilgili görev açılır. */
export default function NotificationRow({ item, testId, onClick }: NotificationRowProps) {
  return (
    <li className="border-b border-line last:border-b-0">
      <button
        type="button"
        data-testid={testId}
        data-read={item.read ? 'true' : 'false'}
        title={item.missionId != null ? 'Görevi aç' : undefined}
        onClick={onClick}
        className={`flex w-full items-center gap-3 border-l-3 px-4 py-2.5 text-left hover:bg-inset focus-visible:-outline-offset-2 ${
          item.read ? 'border-l-transparent text-muted' : 'border-l-warn font-medium text-fg'
        }`}
      >
        <span className="min-w-0 flex-1">
          <span className="block break-words">{item.message}</span>
          <span className="num text-small font-normal text-muted">{formatDateTime(item.createdAt)}</span>
        </span>
        {item.missionId != null && <ChevronRight aria-hidden size={18} className="shrink-0 text-action" />}
      </button>
    </li>
  )
}
