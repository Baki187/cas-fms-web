/** Henüz geliştirilmemiş ekranlar için yer tutucu. */
export default function PlaceholderPage({ title }: { title: string }) {
  return (
    <section className="border border-line bg-panel p-6">
      <h1 data-testid="page-title" className="font-mono text-2xl font-bold tracking-wider text-accent">
        {title}
      </h1>
      <p className="mt-3 text-sm text-muted">Bu ekran Faz 3'te geliştirilecek.</p>
    </section>
  )
}
