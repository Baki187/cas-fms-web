import { useNavigate } from 'react-router-dom'
import { OctagonX } from 'lucide-react'
import { PageTitle } from '../components/Page'
import Button from '../components/ui/Button'
import { useAuth } from '../context/AuthContext'
import { ROLE_HOME } from '../types/auth'

export default function UnauthorizedPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const home = user ? ROLE_HOME[user.role] : '/login'

  return (
    <section className="mx-auto mt-16 flex max-w-md flex-col items-center rounded-panel border border-line bg-panel p-8 text-center">
      <OctagonX aria-hidden size={36} className="mb-3 text-danger" />
      <PageTitle>Yetkisiz erişim</PageTitle>
      <p className="mt-2 mb-6 text-muted">Bu sayfaya erişim yetkiniz bulunmuyor.</p>
      <Button variant="primary" size="lg" data-testid="unauthorized-home" onClick={() => navigate(home, { replace: true })}>
        Ana sayfaya dön
      </Button>
    </section>
  )
}
