import { useEffect, useState } from 'react'

import { cn } from '@/lib/utils'

export interface SectionLink {
  id: string
  label: string
}

/**
 * Anchored navigation for long record pages: one entry per section, the one in view highlighted.
 * Shown beside the content on wide screens only.
 */
export function SectionNav({ sections }: { sections: SectionLink[] }) {
  const [active, setActive] = useState(sections[0]?.id)

  useEffect(() => {
    if (typeof IntersectionObserver === 'undefined') return
    const observer = new IntersectionObserver(
      (entries) => {
        const visible = entries.filter((entry) => entry.isIntersecting).sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top)
        if (visible[0]) setActive(visible[0].target.id)
      },
      { rootMargin: '-15% 0px -60% 0px' },
    )
    for (const section of sections) {
      const element = document.getElementById(section.id)
      if (element) observer.observe(element)
    }
    return () => observer.disconnect()
  }, [sections])

  return (
    <nav aria-label="Seções da página" className="sticky top-28 hidden self-start xl:block">
      <ul className="space-y-1 text-sm">
        {sections.map((section) => (
          <li key={section.id}>
            <a href={`#${section.id}`} aria-current={active === section.id ? 'true' : undefined}
              onClick={(event) => {
                event.preventDefault()
                document.getElementById(section.id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
                setActive(section.id)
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
