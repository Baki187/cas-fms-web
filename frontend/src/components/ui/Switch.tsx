const TONES = {
  warn: { text: 'text-warn', track: 'border-warn bg-warn' },
  action: { text: 'text-action', track: 'border-action bg-action' },
}

interface SwitchProps {
  label: string
  description: string
  testId: string
  checked: boolean
  disabled?: boolean
  /** Açıkken renk: sistemi etkileyen ayar → warn (varsayılan), kişisel tercih → action. */
  tone?: keyof typeof TONES
  onToggle: (on: boolean) => void
}

/** Açık / kapalı anahtarı (`aria-checked`). */
export default function Switch({ label, description, testId, checked, disabled = false, tone = 'warn', onToggle }: SwitchProps) {
  return (
    <div className="mt-4 flex items-center justify-between gap-6 border-t border-line pt-4 first:mt-0 first:border-t-0 first:pt-0">
      <div>
        <div className="font-medium">{label}</div>
        <p className="text-small text-muted">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={label}
        data-testid={testId}
        disabled={disabled}
        onClick={() => onToggle(!checked)}
        className="flex h-10 shrink-0 items-center gap-3 rounded-control px-2 font-display font-semibold enabled:hover:bg-inset disabled:cursor-not-allowed"
      >
        <span className={checked ? TONES[tone].text : 'text-muted'}>{checked ? 'Açık' : 'Kapalı'}</span>
        <span
          aria-hidden
          className={`flex h-6 w-11 items-center rounded-full border px-0.5 ${checked ? `justify-end ${TONES[tone].track}` : 'border-control bg-bg'}`}
        >
          <span className={`size-4.5 rounded-full ${checked ? 'bg-bg' : 'bg-muted'}`} />
        </span>
      </button>
    </div>
  )
}
