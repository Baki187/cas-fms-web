interface TabsProps<K extends string> {
  /** data-testid öneki: sekme "{prefix}-{key}", kaydedilmemiş değişiklik noktası "{prefix}-{key}-dirty". */
  prefix: string
  label: string
  tabs: { key: K; label: string }[]
  selected: K
  dirty?: Partial<Record<K, boolean>>
  onSelect: (key: K) => void
}

export default function Tabs<K extends string>({ prefix, label, tabs, selected, dirty, onSelect }: TabsProps<K>) {
  return (
    <div role="tablist" aria-label={label} className="mb-4 flex flex-wrap border-b border-line">
      {tabs.map((t) => (
        <button
          key={t.key}
          type="button"
          role="tab"
          aria-selected={selected === t.key}
          data-testid={`${prefix}-${t.key}`}
          onClick={() => onSelect(t.key)}
          className={`-mb-px inline-flex h-11 items-center gap-2 border-b-2 px-4 font-display text-body font-semibold transition-colors duration-150 focus-visible:-outline-offset-2 ${
            selected === t.key ? 'border-action text-action' : 'border-transparent text-muted hover:text-fg'
          }`}
        >
          {t.label}
          {dirty?.[t.key] && (
            <span data-testid={`${prefix}-${t.key}-dirty`} title="Kaydedilmemiş değişiklik" className="text-small text-warn">
              ●
            </span>
          )}
        </button>
      ))}
    </div>
  )
}
