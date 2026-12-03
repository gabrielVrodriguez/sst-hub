import type { ReactNode } from 'react'

import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

interface SectionPanelProps {
  title: string
  description?: string
  actions?: ReactNode
  children: ReactNode
}

/** Titled panel grouping related fields, records or status information. */
export function SectionPanel({ title, description, actions, children }: SectionPanelProps) {
  return (
    <Card className="gap-4 py-4 shadow-none">
      <CardHeader className="px-4">
        <CardTitle className="text-base">{title}</CardTitle>
        {description && <CardDescription>{description}</CardDescription>}
        {actions && <CardAction>{actions}</CardAction>}
      </CardHeader>
      <CardContent className="px-4">{children}</CardContent>
    </Card>
  )
}
