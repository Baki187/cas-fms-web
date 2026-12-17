import { useState } from 'react'
import { usersApi } from '../../api/admin'
import ConfirmDialog from '../../components/ConfirmDialog'
import CrudSection from '../../components/CrudSection'
import type { RowContext } from '../../components/CrudSection'
import type { Column } from '../../components/DataTable'
import type { FieldDef } from '../../components/FormFields'
import Page from '../../components/Page'
import StatusBadge from '../../components/StatusBadge'
import { btnPrimary, btnWarn, inputBase } from '../../components/ui'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import { useFormErrors } from '../../hooks/useFormErrors'
import type { FormErrors } from '../../hooks/useFormErrors'
import type { AdminUser } from '../../types/admin'
import { ROLE_LABELS } from '../../types/auth'
import type { Role } from '../../types/auth'

const ROLES: Role[] = ['ADMIN', 'PLANNER', 'PILOT']

const FIELDS: FieldDef[] = [
  { name: 'serviceNumber', label: 'Sicil no', type: 'text', placeholder: '6–10 haneli' },
  { name: 'fullName', label: 'Ad soyad', type: 'text' },
  { name: 'rank', label: 'Rütbe', type: 'text' },
  { name: 'role', label: 'Rol', type: 'select', options: ROLES.map((r) => ({ value: r, label: ROLE_LABELS[r] })) },
  { name: 'password', label: 'Parola', type: 'password', placeholder: 'En az 8 karakter' },
]

const COLUMNS: Column<AdminUser>[] = [
  { header: 'Sicil no', render: (u) => u.serviceNumber, className: 'font-mono' },
  { header: 'Rütbe', render: (u) => u.rank },
  { header: 'Ad soyad', render: (u) => u.fullName },
  { header: 'Rol', render: (u) => <span data-testid={`user-role-${u.id}`}>{ROLE_LABELS[u.role]}</span> },
  {
    header: 'Durum',
    render: (u) =>
      u.active ? (
        <StatusBadge label="Aktif" tone="ok" testId={`user-status-${u.id}`} />
      ) : (
        <StatusBadge label="Askıda" tone="danger" testId={`user-status-${u.id}`} />
      ),
  },
]

/** /admin/users — Kullanıcılar (REQ-USER-01..03). */
export default function UsersPage() {
  const pageErrors = useFormErrors()
  const { user: currentUser } = useAuth()
  const showToast = useToast()
  const [statusTarget, setStatusTarget] = useState<{ user: AdminUser; reload: () => Promise<void> } | null>(null)
  const [statusBusy, setStatusBusy] = useState(false)

  async function changeStatus() {
    if (!statusTarget) return
    const { user, reload } = statusTarget
    setStatusBusy(true)
    try {
      await usersApi.changeStatus(user.id, !user.active)
      pageErrors.clear()
      showToast(user.active ? 'Hesap askıya alındı' : 'Hesap etkinleştirildi')
      await reload()
    } catch (e) {
      pageErrors.setFromError(e)
    } finally {
      setStatusBusy(false)
      setStatusTarget(null)
    }
  }

  function rowActions(user: AdminUser, { reload }: RowContext) {
    const isSelf = user.id === currentUser?.id
    return (
      <>
        <RoleChanger key={user.role} user={user} reload={reload} pageErrors={pageErrors} />
        {user.active ? (
          <button
            type="button"
            data-testid={`user-suspend-${user.id}`}
            disabled={isSelf}
            title={isSelf ? 'Kendi hesabınızı askıya alamazsınız' : undefined}
            onClick={() => setStatusTarget({ user, reload })}
            className={btnWarn}
          >
            Askıya Al
          </button>
        ) : (
          <button
            type="button"
            data-testid={`user-activate-${user.id}`}
            onClick={() => setStatusTarget({ user, reload })}
            className={btnPrimary}
          >
            Etkinleştir
          </button>
        )}
      </>
    )
  }

  return (
    <Page title="Kullanıcılar" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <CrudSection<AdminUser>
        resource="user"
        itemLabel="Kullanıcı"
        api={usersApi}
        columns={COLUMNS}
        fields={FIELDS}
        pageErrors={pageErrors}
        emptyMessage="Kayıtlı kullanıcı yok"
        describe={(u) => `${u.rank} ${u.fullName}`}
        extraActions={rowActions}
      />

      {statusTarget && (
        <ConfirmDialog
          title={statusTarget.user.active ? 'Hesabı Askıya Al' : 'Hesabı Etkinleştir'}
          message={
            statusTarget.user.active
              ? `${statusTarget.user.rank} ${statusTarget.user.fullName} (${statusTarget.user.serviceNumber}) askıya alınsın mı? Kullanıcı sisteme giriş yapamayacak.`
              : `${statusTarget.user.rank} ${statusTarget.user.fullName} (${statusTarget.user.serviceNumber}) etkinleştirilsin mi?`
          }
          confirmLabel={statusTarget.user.active ? 'Askıya Al' : 'Etkinleştir'}
          busy={statusBusy}
          onConfirm={changeStatus}
          onCancel={() => setStatusTarget(null)}
        />
      )}
    </Page>
  )
}

/** Satırdaki rol değiştirme: açılır liste + kaydet. Rol değişmediyse kaydet pasiftir. */
function RoleChanger({ user, reload, pageErrors }: { user: AdminUser; reload: () => Promise<void>; pageErrors: FormErrors }) {
  const showToast = useToast()
  const [role, setRole] = useState<Role>(user.role)
  const [saving, setSaving] = useState(false)

  async function save() {
    setSaving(true)
    try {
      await usersApi.changeRole(user.id, role)
      pageErrors.clear()
      showToast('Rol güncellendi')
      await reload()
    } catch (e) {
      pageErrors.setFromError(e)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="flex gap-1">
      <select
        data-testid={`user-role-select-${user.id}`}
        aria-label="Yeni rol"
        value={role}
        onChange={(e) => setRole(e.target.value as Role)}
        className={`${inputBase} w-auto border-line py-1 text-xs`}
      >
        {ROLES.map((r) => (
          <option key={r} value={r}>
            {ROLE_LABELS[r]}
          </option>
        ))}
      </select>
      <button
        type="button"
        data-testid={`user-role-save-${user.id}`}
        disabled={saving || role === user.role}
        onClick={save}
        className={btnPrimary}
      >
        Kaydet
      </button>
    </div>
  )
}
