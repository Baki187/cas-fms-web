/** Henüz yapılmamış görsel modüller (harita, 3D hangar) için kenarlıklı yer tutucu. */
export default function PlaceholderBox({ testId, label, className = 'h-64' }: { testId: string; label: string; className?: string }) {
  return (
    <div
      data-testid={testId}
      className={`flex items-center justify-center border border-dashed border-line bg-bg font-mono text-xs uppercase tracking-widest text-muted ${className}`}
    >
      {label}
    </div>
  )
}
