import { CircleCheck, Clock, LoaderCircle, TriangleAlert } from 'lucide-react'

import { Badge } from '@/components/ui/badge'
import { OUTBOX_STATUS_LABELS, type OutboxEventStatus } from '@/features/outbox/labels'
import { cn } from '@/lib/utils'

const presentation: Record<OutboxEventStatus, { className: string; Icon: typeof CircleCheck }> = {
  PENDING: { className: 'bg-warning text-warning-foreground border-transparent', Icon: Clock },
  PROCESSING: { className: 'border-primary/30 bg-accent text-accent-foreground', Icon: LoaderCircle },
  PROCESSED: { className: 'bg-success text-success-foreground border-transparent', Icon: CircleCheck },
  FAILED: { className: 'bg-destructive text-white border-transparent', Icon: TriangleAlert },
}

/** Integration event status with text and icon (never color alone). */
export function EventStatusBadge({ status }: { status: OutboxEventStatus }) {
  const { className, Icon } = presentation[status]
  return (
    <Badge variant="outline" className={cn('gap-1', className)}>
      <Icon aria-hidden="true" />
      {OUTBOX_STATUS_LABELS[status]}
    </Badge>
  )
}
