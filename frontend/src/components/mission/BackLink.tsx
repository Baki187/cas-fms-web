import { Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'

/** Görev ekranlarından listeye dönüş. */
export default function BackLink({ to, testId }: { to: string; testId: string }) {
  return (
    <Link to={to} data-testid={testId} className="inline-flex items-center gap-1.5 text-small font-medium text-action hover:underline">
      <ArrowLeft aria-hidden size={15} />
      Görevlerim
    </Link>
  )
}
