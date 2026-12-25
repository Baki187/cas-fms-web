import { useEffect } from 'react'
import { useBlocker } from 'react-router-dom'
import ConfirmDialog from './ConfirmDialog'

let unsaved = false

/** Açık sayfada kaydedilmemiş değişiklik var mı? Adres değiştirmeden önce iş yapan eylemler (çıkış) için. */
export function hasUnsavedChanges(): boolean {
  return unsaved
}

/**
 * `when` doğruyken sayfadan ayrılmayı (menü, bildirim, geri) onaya bağlar; sekme kapatılırken veya sayfa
 * yenilenirken tarayıcının kendi uyarısı çıkar. Sayfada tek bir tane bulunmalıdır (router tek engel destekler).
 */
export default function UnsavedChangesGuard({ when }: { when: boolean }) {
  const blocker = useBlocker(when)

  useEffect(() => {
    if (!when) return
    unsaved = true
    function onBeforeUnload(event: BeforeUnloadEvent) {
      event.preventDefault()
    }
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => {
      unsaved = false
      window.removeEventListener('beforeunload', onBeforeUnload)
    }
  }, [when])

  if (blocker.state !== 'blocked') return null
  return <LeaveDialog onConfirm={blocker.proceed} onCancel={blocker.reset} />
}

export function LeaveDialog({ busy, onConfirm, onCancel }: { busy?: boolean; onConfirm: () => void; onCancel: () => void }) {
  return (
    <ConfirmDialog
      title="Kaydedilmemiş değişiklikler"
      message="Kaydedilmemiş değişiklikler var. Sayfadan çıkılırsa kaybolacak. Devam edilsin mi?"
      confirmLabel="Sayfadan çık"
      busy={busy}
      onConfirm={onConfirm}
      onCancel={onCancel}
    />
  )
}
