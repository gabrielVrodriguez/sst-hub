import { ArrowLeft } from 'lucide-react'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { useDemoMode } from '@/demo/demo-context'
import { cn } from '@/lib/utils'

interface RecordHeaderProps {
  /** Small label above the title (the kind of record). */
  eyebrow: string
  /** The record's name, shown in large uppercase teal. */
  title: string
  /** Short identifier shown next to the title, e.g. "#42". */
  code?: string
  backTo: string
  backLabel: string
  /** Context chips (status badge, company, dates). */
  chips?: ReactNode
  actions?: ReactNode
}

/**
 * Header of a record page: back link, kind, name, identifier, context chips and the primary
 * actions. It sticks to the top and condenses while the page scrolls, so the actions stay at hand.
 */
export function RecordHeader({ eyebrow, title, code, backTo, backLabel, chips, actions }: RecordHeaderProps) {
  const sentinel = useRef<HTMLDivElement>(null)
  const [compact, setCompact] = useState(false)
  // The demo banner is sticky too and must stay visible, so the header scrolls away in demo mode.
  const { active: demo } = useDemoMode()

  useEffect(() => {
    const target = sentinel.current
    if (!target || typeof IntersectionObserver === 'undefined') return
    const observer = new IntersectionObserver(([entry]) => setCompact(!entry.isIntersecting))
    observer.observe(target)
    return () => observer.disconnect()
  }, [])

  return (
    <>
      <div ref={sentinel} aria-hidden="true" className="h-px" />
      <header data-compact={compact || undefined}
        className={cn(
          '-mx-4 -mt-5 mb-5 border-b bg-card px-4 transition-[padding] md:-mx-6 md:px-6',
          !demo && 'sticky top-12 z-20 md:top-0',
          compact && !demo ? 'py-2 shadow-sm' : 'py-4',
        )}>
        <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div className="flex min-w-0 items-start gap-2">
            <Link to={backTo} aria-label={backLabel} title={backLabel}
              className="mt-0.5 grid size-8 shrink-0 place-items-center rounded-md text-muted-foreground transition-colors hover:bg-accent hover:text-accent-foreground">
              <ArrowLeft aria-hidden="true" className="size-5" />
            </Link>
            <div className="min-w-0">
              <p className={cn('text-xs text-muted-foreground', compact && 'hidden')}>{eyebrow}</p>
              <h1 className={cn('flex flex-wrap items-baseline gap-x-2 font-bold tracking-tight text-title uppercase', compact ? 'text-lg' : 'text-2xl')}>
                <span className="min-w-0 break-words">{title}</span>
                {code && <span className="text-sm font-normal tracking-normal text-muted-foreground normal-case">{code}</span>}
              </h1>
              {chips && <div className={cn('mt-2 flex flex-wrap items-center gap-2', compact && 'hidden')}>{chips}</div>}
            </div>
          </div>
          {actions && <div className="flex shrink-0 flex-wrap gap-2 md:justify-end">{actions}</div>}
        </div>
      </header>
    </>
  )
}

/** A context chip for RecordHeader: "Label: value" on a quiet surface. */
export function RecordChip({ label, children }: { label?: string; children: ReactNode }) {
  return (
    <span className="inline-flex items-center gap-1 rounded-md border bg-muted/60 px-2 py-0.5 text-xs text-muted-foreground">
      {label && <span>{label}:</span>}
      <span className="font-semibold text-foreground">{children}</span>
    </span>
  )
}
