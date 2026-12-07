import { CalendarClock, CircleCheck, CircleX, Hourglass } from 'lucide-react'

import { Badge } from '@/components/ui/badge'
import { EXAM_STATUS_LABELS, type ExamStatus } from '@/features/exams/labels'
import { cn } from '@/lib/utils'

const presentation: Record<ExamStatus, { className: string; Icon: typeof CircleCheck }> = {
  SCHEDULED: { className: 'border-primary/30 bg-accent text-accent-foreground', Icon: CalendarClock },
  RESULT_PENDING: { className: 'bg-warning text-warning-foreground border-transparent', Icon: Hourglass },
  COMPLETED: { className: 'bg-success text-success-foreground border-transparent', Icon: CircleCheck },
  CANCELLED: { className: 'border-border bg-muted text-muted-foreground', Icon: CircleX },
}

/** Exam status with text and icon (never color alone). */
export function ExamStatusBadge({ status }: { status: ExamStatus }) {
  const { className, Icon } = presentation[status]
  return (
    <Badge variant="outline" className={cn('gap-1', className)}>
      <Icon aria-hidden="true" />
      {EXAM_STATUS_LABELS[status]}
    </Badge>
  )
}
