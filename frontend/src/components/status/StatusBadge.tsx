import { CircleCheck, CircleX } from 'lucide-react'

import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import type { HealthStatus } from '@/api/health'

const presentation: Record<HealthStatus, { label: string; className: string; Icon: typeof CircleCheck }> = {
  UP: { label: 'Disponível', className: 'bg-success text-success-foreground', Icon: CircleCheck },
  DOWN: { label: 'Indisponível', className: 'bg-destructive text-white', Icon: CircleX },
}

/** Semantic status indicator: always text plus icon, never color alone. */
export function StatusBadge({ status }: { status: HealthStatus }) {
  const { label, className, Icon } = presentation[status]
  return (
    <Badge className={cn('gap-1 border-transparent', className)}>
      <Icon aria-hidden="true" />
      {label}
    </Badge>
  )
}
