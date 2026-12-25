import { adminAccountsApi } from '../../api/system'
import UserManagement from '../../components/UserManagement'
import type { Role } from '../../types/auth'

const ROLES: Role[] = ['ADMIN', 'SUPER_ADMIN']

/** /super-admin/admins — Yönetici Hesapları (REQ-USER-04, REQ-USER-05). */
export default function AdminAccountsPage() {
  return (
    <UserManagement
      title="Yönetici hesapları"
      resource="admin"
      itemLabel="Yönetici"
      api={adminAccountsApi}
      assignableRoles={ROLES}
      emptyMessage="Kayıtlı yönetici yok"
    />
  )
}
