import type { ReactNode } from 'react'

import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

interface SectionPanelProps {
  /** Anchor target for SectionNav. */
  id?: string
  title: string
  description?: string
  actions?: ReactNode
  children: ReactNode
}

/** Titled panel grouping related fields, records or status information. */
export function SectionPanel({ id, title, description, actions, children }: SectionPanelProps) {
  return (
    <Card id={id} role={id ? 'region' : undefined} aria-label={id ? title : undefined} className="scroll-mt-32 gap-4 py-5 shadow-xs">
      <CardHeader className="px-5">
        <CardTitle className="text-lg font-semibold text-title">{title}</CardTitle>
        {description && <CardDescription>{description}</CardDescription>}
        {actions && <CardAction>{actions}</CardAction>}
      </CardHeader>
      <CardContent className="px-5">{children}</CardContent>
    </Card>
  )
}
