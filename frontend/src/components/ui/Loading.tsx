/** "Yükleniyor…" metni ve sabit yükseklikte iskelet satırlar: içerik gelince sayfa zıplamaz. */
export default function Loading({ rows = 3 }: { rows?: number }) {
  return (
    <div role="status" className="py-2 text-muted">
      <p className="mb-3">Yükleniyor…</p>
      <div aria-hidden className="space-y-2">
        {Array.from({ length: rows }, (_, i) => (
          <div key={i} className="h-9 rounded-panel bg-inset/60" />
        ))}
      </div>
    </div>
  )
}
