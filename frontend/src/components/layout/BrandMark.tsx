/** SST Hub product mark: a shield with a health cross, drawn in the brand color. */
export function BrandMark({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" aria-hidden="true" className={className}>
      <rect width="32" height="32" rx="7" fill="var(--primary)" />
      <path
        d="M16 7.5 9 10.4v5.2c0 4.3 3 8 7 9 4-1 7-4.7 7-9v-5.2L16 7.5Z"
        fill="none"
        stroke="var(--primary-foreground)"
        strokeWidth="2"
        strokeLinejoin="round"
      />
      <path
        d="M16 12v7M12.5 15.5h7"
        stroke="var(--primary-foreground)"
        strokeWidth="2"
        strokeLinecap="round"
      />
    </svg>
  )
}
