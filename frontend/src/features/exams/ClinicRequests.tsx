import { CircleCheck, CloudOff, Hourglass, SearchX, TriangleAlert } from 'lucide-react'

import type { ClinicRequest } from '@/api/exams'
import { formatDuration } from '@/lib/dates'
import { cn } from '@/lib/utils'
import { CLINIC_OUTCOME_LABELS, type ClinicRequestOutcome } from './labels'

const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' })

const presentation: Record<ClinicRequestOutcome, { className: string; Icon: typeof CircleCheck }> = {
  COMPLETED: { className: 'text-success', Icon: CircleCheck },
  PENDING: { className: 'text-warning', Icon: Hourglass },
  NOT_FOUND: { className: 'text-destructive', Icon: SearchX },
  UNAVAILABLE: { className: 'text-destructive', Icon: CloudOff },
  INVALID_RESPONSE: { className: 'text-destructive', Icon: TriangleAlert },
}

/** Requests to the clinic, most recent first: time, outcome (icon plus text), duration and summary. */
export function ClinicRequests({ requests }: { requests: ClinicRequest[] }) {
  if (requests.length === 0) {
    return <p className="text-sm text-muted-foreground">Nenhuma consulta realizada.</p>
  }
  return (
    <ul className="divide-y text-sm">
      {requests.map((request, index) => {
        const { className, Icon } = presentation[request.outcome]
        return (
          <li key={`${request.requestedAt}-${index}`} className="py-2 first:pt-0 last:pb-0">
            <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-0.5">
              <span className={cn('inline-flex items-center gap-1.5 font-medium', className)}>
                <Icon aria-hidden="true" className="size-4" />
                {CLINIC_OUTCOME_LABELS[request.outcome]}
              </span>
              <span className="text-xs text-muted-foreground tabular-nums">
                <time dateTime={request.requestedAt}>{dateTime.format(new Date(request.requestedAt))}</time>
                {' · '}
                {formatDuration(request.durationMs)}
              </span>
            </div>
            {request.summary && <p className="mt-0.5 break-words text-muted-foreground">{request.summary}</p>}
          </li>
        )
      })}
    </ul>
  )
}
