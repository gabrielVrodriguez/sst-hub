import type { ExamHistoryEntry } from '@/api/exams'
import { EXAM_STATUS_LABELS } from './labels'

const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/** Vertical timeline of status changes, oldest first. */
export function ExamHistory({ history }: { history: ExamHistoryEntry[] }) {
  return (
    <ol className="relative space-y-4 border-l pl-4">
      {history.map((entry, index) => (
        <li key={`${entry.changedAt}-${index}`} className="relative">
          <span aria-hidden="true" className="absolute top-1.5 -left-[21px] size-2.5 rounded-full border-2 border-card bg-primary" />
          <p className="text-sm font-medium">
            {entry.fromStatus && entry.fromStatus !== entry.toStatus
              ? `${EXAM_STATUS_LABELS[entry.fromStatus]} → ${EXAM_STATUS_LABELS[entry.toStatus]}`
              : EXAM_STATUS_LABELS[entry.toStatus]}
          </p>
          <p className="text-xs text-muted-foreground"><time dateTime={entry.changedAt}>{dateTime.format(new Date(entry.changedAt))}</time></p>
          {entry.note && <p className="mt-0.5 text-sm">{entry.note}</p>}
        </li>
      ))}
    </ol>
  )
}
