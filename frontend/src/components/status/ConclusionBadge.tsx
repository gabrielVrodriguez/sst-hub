import { CircleCheck, CircleX } from 'lucide-react'

import { Badge } from '@/components/ui/badge'
import { CONCLUSION_LABELS, type ProfessionalConclusion } from '@/features/exams/labels'
import { cn } from '@/lib/utils'

const presentation: Record<ProfessionalConclusion, { className: string; Icon: typeof CircleCheck }> = {
  FIT: { className: 'bg-success text-success-foreground border-transparent', Icon: CircleCheck },
  UNFIT: { className: 'bg-destructive text-white border-transparent', Icon: CircleX },
}

/** The clinic's professional conclusion with text and icon (never color alone). */
export function ConclusionBadge({ conclusion }: { conclusion: ProfessionalConclusion }) {
  const { className, Icon } = presentation[conclusion]
  return (
    <Badge variant="outline" className={cn('gap-1', className)}>
      <Icon aria-hidden="true" />
      {CONCLUSION_LABELS[conclusion]}
    </Badge>
  )
}
