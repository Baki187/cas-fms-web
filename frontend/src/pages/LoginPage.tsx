import type { FormEvent } from 'react'
import ServerStatus from '../components/ServerStatus'

export default function LoginPage() {
  // Giriş Faz 1'de backend'e bağlanacak; şimdilik buton hiçbir şey yapmaz.
  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
  }

  return (
    <main className="flex min-h-full flex-col items-center justify-center px-4">
      <div className="w-full max-w-sm">
        <header className="mb-8 text-center">
          <h1 className="font-mono text-4xl font-bold tracking-[0.3em] text-accent">CAS-FMS</h1>
          <p className="mt-3 text-sm text-muted">
            Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi
          </p>
        </header>

        <form onSubmit={handleSubmit} className="border border-line bg-panel p-6">
          <label htmlFor="serviceNumber" className="mb-1 block text-xs uppercase tracking-wider text-muted">
            Sicil No
          </label>
          <input
            id="serviceNumber"
            name="serviceNumber"
            type="text"
            inputMode="numeric"
            autoComplete="username"
            data-testid="login-service-number"
            className="mb-4 w-full border border-line bg-bg px-3 py-2 font-mono text-fg outline-none focus:border-accent"
          />

          <label htmlFor="password" className="mb-1 block text-xs uppercase tracking-wider text-muted">
            Parola
          </label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="current-password"
            data-testid="login-password"
            className="mb-6 w-full border border-line bg-bg px-3 py-2 font-mono text-fg outline-none focus:border-accent"
          />

          <button
            type="submit"
            data-testid="login-submit"
            className="w-full border border-accent bg-accent/10 py-2 font-mono font-bold uppercase tracking-widest text-accent hover:bg-accent hover:text-bg"
          >
            Giriş
          </button>
        </form>

        <footer className="mt-6 flex justify-center">
          <ServerStatus />
        </footer>
      </div>
    </main>
  )
}
