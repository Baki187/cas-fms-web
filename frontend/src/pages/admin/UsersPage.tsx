import { usersApi } from '../../api/admin'
import UserManagement from '../../components/UserManagement'
import { useAuth } from '../../context/AuthContext'
import type { AdminUser } from '../../types/admin'
import type { Role } from '../../types/auth'

/** Yönetici'nin yönetebildiği ve atayabildiği roller (REQ-USER-04). */
const ADMIN_MANAGED: Role[] = ['PLANNER', 'PILOT']
const ALL_ROLES: Role[] = ['SUPER_ADMIN', 'ADMIN', 'PLANNER', 'PILOT']

/** /admin/users — Kullanıcılar (REQ-USER-01..04). */
export default function UsersPage() {
  const { user } = useAuth()
  const roles = user?.role === 'SUPER_ADMIN' ? ALL_ROLES : ADMIN_MANAGED

  return (
    <UserManagement
      title="Kullanıcılar"
      resource="user"
      itemLabel="Kullanıcı"
      api={usersApi}
      assignableRoles={roles}
      canManage={(target: AdminUser) => roles.includes(target.role)}
      emptyMessage="Kayıtlı kullanıcı yok"
    />
  )
}
