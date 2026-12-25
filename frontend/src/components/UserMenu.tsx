import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { ChevronDown, SlidersHorizontal, UserRound } from 'lucide-react'
import { ROLE_LABELS } from '../types/auth'
import type { CurrentUser } from '../types/auth'

const ITEMS = [
  { testId: 'user-menu-profile', to: '/profile', label: 'Profilim', icon: UserRound },
  { testId: 'user-menu-ui', to: '/profile?tab=ui', label: 'Arayüz ayarları', icon: SlidersHorizontal },
]

/** Üst çubuktaki kullanıcı adı ve rolü; tıklayınca hesap bağlantıları açılır. */
export default function UserMenu({ user }: { user: CurrentUser }) {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  // Dışarı tıklanınca veya Esc ile kapanır
  useEffect(() => {
    if (!open) return
    function onClick(event: MouseEvent) {
      if (!containerRef.current?.contains(event.target as Node)) setOpen(false)
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onClick)
      document.removeEventListener('keydown', onKey)
    }
  }, [open])

  return (
    <div ref={containerRef} className="relative border-l border-line pl-3">
      <button
        type="button"
        data-testid="user-menu"
        aria-expanded={open}
        onClick={() => setOpen(!open)}
        className="flex items-center gap-2 rounded-control px-2 py-1 text-right hover:bg-inset"
      >
        <span>
          <span data-testid="current-user" className="block font-medium whitespace-nowrap">
            {user.rank} {user.fullName}
          </span>
          <span data-testid="current-role" className="block text-small text-muted">
            {ROLE_LABELS[user.role]}
          </span>
        </span>
        <ChevronDown aria-hidden size={16} className="text-muted" />
      </button>
      {open && (
        <ul data-testid="user-menu-list" className="absolute right-0 z-30 mt-2 w-52 animate-open rounded-control border border-control bg-panel py-1">
          {ITEMS.map(({ testId, to, label, icon: Icon }) => (
            <li key={testId}>
              <Link
                to={to}
                data-testid={testId}
                onClick={() => setOpen(false)}
                className="flex h-10 items-center gap-3 px-4 font-medium hover:bg-inset focus-visible:-outline-offset-2"
              >
                <Icon aria-hidden size={17} />
                {label}
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
