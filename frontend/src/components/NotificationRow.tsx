import type { Notification } from '../types/notification'
import { formatDateTime } from '../utils/format'

interface NotificationRowProps {
  item: Notification
  testId: string
  onClick: () => void
}

/** Tek bildirim (zil listesi ve Bildirimler sayfası); tıklayınca okundu olur. */
export default function NotificationRow({ item, testId, onClick }: NotificationRowProps) {
  return (
    <li className="border-b border-line last:border-b-0">
      <button
        type="button"
        data-testid={testId}
        data-read={item.read ? 'true' : 'false'}
        onClick={onClick}
        className={`block w-full px-4 py-2 text-left hover:bg-bg ${
          item.read ? 'text-muted' : 'border-l-2 border-l-warn text-fg'
        }`}
      >
        <span className="block text-sm break-words">{item.message}</span>
        <span className="font-mono text-[11px] text-muted">{formatDateTime(item.createdAt)}</span>
      </button>
    </li>
  )
}
