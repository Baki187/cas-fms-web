import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { ROLE_HOME } from '../types/auth'

export default function UnauthorizedPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const home = user ? ROLE_HOME[user.role] : '/login'

  return (
    <section className="mx-auto mt-16 max-w-md border border-danger bg-panel p-6 text-center">
      <h1 data-testid="page-title" className="font-mono text-2xl font-bold tracking-wider text-danger">
        Yetkisiz Erişim
      </h1>
      <p className="mt-3 text-sm text-muted">Bu sayfaya erişim yetkiniz bulunmuyor.</p>
      <button
        type="button"
        data-testid="unauthorized-home"
        onClick={() => navigate(home, { replace: true })}
        className="mt-6 border border-accent bg-accent/10 px-6 py-2 font-mono text-sm font-bold uppercase tracking-widest text-accent hover:bg-accent hover:text-bg"
      >
        Ana Sayfaya Dön
      </button>
    </section>
  )
}
