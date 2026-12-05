import { useEffect, useRef, useState } from 'react'

import { cn } from '@/lib/utils'

import { pickActiveSection } from './active-section'

export interface SectionLink {
  id: string
  label: string
}

const SCROLL_KEYS = new Set(['ArrowUp', 'ArrowDown', 'PageUp', 'PageDown', 'Home', 'End', ' '])
/** Just below the sticky record header: sections scroll to 128 px (`scroll-mt-32`), plus a margin. */
const READING_LINE = 160

/**
 * Anchored navigation for long record pages: one entry per section, the one in view highlighted.
 * A clicked entry stays highlighted until the user scrolls by hand: near the end of the page the
 * scroll position alone would point at the last section. Shown beside the content on wide screens only.
 */
export function SectionNav({ sections }: { sections: SectionLink[] }) {
  const [active, setActive] = useState(sections[0]?.id)
  const pinned = useRef(false)

  useEffect(() => {
    let frame = 0
    const update = () => {
      frame = 0
      if (pinned.current) return
      const elements = sections.map((section) => document.getElementById(section.id))
      const tops = elements.map((element) => element?.getBoundingClientRect().top ?? Number.POSITIVE_INFINITY)
      const root = document.documentElement
      const scrolledToBottom = window.scrollY > 0 && window.scrollY + window.innerHeight >= root.scrollHeight - 2
      const index = pickActiveSection(tops, READING_LINE, scrolledToBottom)
      if (index >= 0) setActive(sections[index].id)
    }
    const schedule = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }
    const release = () => {
      pinned.current = false
      schedule()
    }
    const releaseOnScrollKey = (event: KeyboardEvent) => {
      if (SCROLL_KEYS.has(event.key)) release()
    }
    update()
    window.addEventListener('scroll', schedule, { passive: true })
    window.addEventListener('resize', schedule)
    window.addEventListener('wheel', release, { passive: true })
    window.addEventListener('touchstart', release, { passive: true })
    window.addEventListener('keydown', releaseOnScrollKey)
    return () => {
      window.removeEventListener('scroll', schedule)
      window.removeEventListener('resize', schedule)
      window.removeEventListener('wheel', release)
      window.removeEventListener('touchstart', release)
      window.removeEventListener('keydown', releaseOnScrollKey)
      if (frame) cancelAnimationFrame(frame)
    }
  }, [sections])

  return (
    <nav aria-label="Seções da página" className="sticky top-28 hidden self-start xl:block">
      <ul className="space-y-1 text-sm">
        {sections.map((section) => (
          <li key={section.id}>
            <a href={`#${section.id}`} aria-current={active === section.id ? 'true' : undefined}
              onClick={(event) => {
                event.preventDefault()
                pinned.current = true
                setActive(section.id)
                document.getElementById(section.id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
              }}
              className={cn(
                'flex items-center gap-2 rounded-md px-2 py-1 transition-colors hover:text-title',
                active === section.id ? 'font-semibold text-title' : 'text-muted-foreground',
              )}>
              <span aria-hidden="true" className={cn('size-1.5 rounded-full', active === section.id ? 'bg-title' : 'bg-border')} />
              {section.label}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  )
}
