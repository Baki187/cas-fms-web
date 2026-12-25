import { useMemo, useState } from 'react'
import { usersApi } from '../api/admin'
import type { CrudApi } from '../api/admin'
import ConfirmDialog from './ConfirmDialog'
import CrudSection from './CrudSection'
import type { RowContext } from './CrudSection'
import type { Column } from './DataTable'
import type { FieldDef } from './FormFields'
import Page from './Page'
import StatusBadge from './StatusBadge'
import Button from './ui/Button'
import { selectClass } from './ui/styles'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import { useFormErrors } from '../hooks/useFormErrors'
import type { FormErrors } from '../hooks/useFormErrors'
import type { AdminUser } from '../types/admin'
import { ROLE_LABELS } from '../types/auth'
import type { Role } from '../types/auth'

const formFields = (roles: Role[]): FieldDef[] => [
  { name: 'serviceNumber', label: 'Sicil no', type: 'text', hint: '6–10 haneli' },
  { name: 'rank', label: 'Rütbe', type: 'text' },
  { name: 'fullName', label: 'Ad soyad', type: 'text' },
  { name: 'role', label: 'Rol', type: 'select', options: roles.map((r) => ({ value: r, label: ROLE_LABELS[r] })) },
  { name: 'password', label: 'Parola', type: 'password', hint: 'En az 8 karakter' },
]

const tableColumns = (resource: string): Column<AdminUser>[] => [
  { header: 'Sicil no', render: (u) => u.serviceNumber, className: 'num' },
  { header: 'Rütbe', render: (u) => u.rank },
  { header: 'Ad soyad', render: (u) => u.fullName },
  { header: 'Rol', render: (u) => <span data-testid={`${resource}-role-${u.id}`}>{ROLE_LABELS[u.role]}</span> },
  {
    header: 'Durum',
    render: (u) =>
      u.active ? (
        <StatusBadge label="Aktif" tone="ok" testId={`${resource}-status-${u.id}`} />
      ) : (
        <StatusBadge label="Askıda" tone="warn" testId={`${resource}-status-${u.id}`} />
      ),
  },
]

interface UserManagementProps {
  title: string
  /** data-testid öneki: "user" → user-table, user-suspend-{id} ... */
  resource: string
  itemLabel: string
  /** Liste ve ekleme uçları. Sabit olmalı (modül düzeyinde). */
  api: Pick<CrudApi<AdminUser>, 'list' | 'create'>
  /** Bu ekranda verilebilecek roller. Sabit olmalı (modül düzeyinde). */
  assignableRoles: Role[]
  /** false dönen satırların eylem butonları pasiftir; asıl kontrol sunucudadır (UserPermissionPolicy). */
  canManage?: (user: AdminUser) => boolean
  emptyMessage: string
}

const NO_PERMISSION = 'Bu kullanıcı üzerinde yetkiniz yok'

/** Hesap listesi + ekleme formu + satırda rol değiştirme ve askıya alma. Kullanıcılar ve Yönetici Hesapları kullanır. */
export default function UserManagement({
  title,
  resource,
  itemLabel,
  api,
  assignableRoles,
  canManage = () => true,
  emptyMessage,
}: UserManagementProps) {
  const columns = useMemo(() => tableColumns(resource), [resource])
  const fields = useMemo(() => formFields(assignableRoles), [assignableRoles])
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
    const allowed = canManage(user)
    return (
      <>
        <RoleChanger
          key={user.role}
          resource={resource}
          user={user}
          roles={assignableRoles}
          allowed={allowed}
          reload={reload}
          pageErrors={pageErrors}
        />
        {user.active ? (
          <Button
            data-testid={`${resource}-suspend-${user.id}`}
            disabled={isSelf || !allowed}
            title={isSelf ? 'Kendi hesabınızı askıya alamazsınız' : allowed ? undefined : NO_PERMISSION}
            onClick={() => setStatusTarget({ user, reload })}
            className="w-28 px-0!"
          >
            Askıya al
          </Button>
        ) : (
          <Button
            data-testid={`${resource}-activate-${user.id}`}
            disabled={!allowed}
            title={allowed ? undefined : NO_PERMISSION}
            onClick={() => setStatusTarget({ user, reload })}
            className="w-28 px-0!"
          >
            Etkinleştir
          </Button>
        )}
      </>
    )
  }

  return (
    <Page title={title} section="Kullanıcı yönetimi" error={pageErrors.message} onDismissError={pageErrors.clear}>
      <CrudSection<AdminUser>
        resource={resource}
        itemLabel={itemLabel}
        api={api}
        columns={columns}
        fields={fields}
        pageErrors={pageErrors}
        emptyMessage={emptyMessage}
        describe={(u) => `${u.rank} ${u.fullName}`}
        extraActions={rowActions}
      />

      {statusTarget && (
        <ConfirmDialog
          title={statusTarget.user.active ? 'Hesabı askıya al' : 'Hesabı etkinleştir'}
          message={
            statusTarget.user.active
              ? `${statusTarget.user.rank} ${statusTarget.user.fullName} (${statusTarget.user.serviceNumber}) askıya alınsın mı? Kullanıcı sisteme giriş yapamayacak.`
              : `${statusTarget.user.rank} ${statusTarget.user.fullName} (${statusTarget.user.serviceNumber}) etkinleştirilsin mi?`
          }
          confirmLabel={statusTarget.user.active ? 'Askıya al' : 'Etkinleştir'}
          tone={statusTarget.user.active ? 'danger' : 'primary'}
          busy={statusBusy}
          onConfirm={changeStatus}
          onCancel={() => setStatusTarget(null)}
        />
      )}
    </Page>
  )
}

interface RoleChangerProps {
  resource: string
  user: AdminUser
  roles: Role[]
  allowed: boolean
  reload: () => Promise<void>
  pageErrors: FormErrors
}

/** Satırdaki rol değiştirme: açılır liste + kaydet. Rol değişmediyse kaydet pasiftir. */
function RoleChanger({ resource, user, roles, allowed, reload, pageErrors }: RoleChangerProps) {
  const showToast = useToast()
  const [role, setRole] = useState<Role>(user.role)
  const [saving, setSaving] = useState(false)
  const changed = role !== user.role
  // Kullanıcının şu anki rolü atanabilir değilse yine de listede görünsün (satır pasiftir)
  const options = roles.includes(user.role) ? roles : [user.role, ...roles]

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
        data-testid={`${resource}-role-select-${user.id}`}
        aria-label="Yeni rol"
        value={role}
        disabled={!allowed}
        title={allowed ? undefined : NO_PERMISSION}
        onChange={(e) => setRole(e.target.value as Role)}
        className={`${selectClass} w-40`}
      >
        {options.map((r) => (
          <option key={r} value={r}>
            {ROLE_LABELS[r]}
          </option>
        ))}
      </select>
      <Button
        data-testid={`${resource}-role-save-${user.id}`}
        disabled={!allowed || saving || !changed}
        onClick={save}
        // Rol değişmedikçe sessiz durur, değişince birincil olur
        variant={changed ? 'primary' : 'quiet'}
        className={changed ? '' : 'disabled:border-transparent disabled:bg-transparent'}
      >
        Kaydet
      </Button>
    </div>
  )
}
