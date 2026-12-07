import { useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { Link } from 'react-router-dom'

import { examsApi } from '@/api/exams'
import { ErrorState } from '@/components/feedback/ErrorState'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { ExamStatusBadge } from '@/components/status/ExamStatusBadge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { EXAM_TYPE_LABELS } from '@/features/exams/labels'
import { formatDate } from '@/lib/dates'

/** Exams of one employee, newest first, with a shortcut to schedule a new one. */
export function EmployeeExams({ employeeId }: { employeeId: number }) {
  const query = useQuery({
    queryKey: ['exams', { employeeId, page: 0 }],
    queryFn: ({ signal }) => examsApi.search({ employeeId, size: 10 }, signal),
  })
  const scheduleLink = `/exames/novo?funcionario=${employeeId}`

  return (
    <SectionPanel
      title="Exames"
      description="Exames ocupacionais deste funcionário."
      actions={
        <Button asChild size="sm" variant="outline">
          <Link to={scheduleLink}><Plus aria-hidden="true" />Agendar exame</Link>
        </Button>
      }
    >
      {query.isPending && <Skeleton className="h-16 w-full" />}
      {query.isError && <ErrorState title="Não foi possível carregar os exames" message={query.error.message} onRetry={() => void query.refetch()} />}
      {query.data && query.data.items.length === 0 && (
        <p className="text-sm text-muted-foreground">Nenhum exame registrado para este funcionário.</p>
      )}
      {query.data && query.data.items.length > 0 && (
        <ul className="divide-y rounded-md border">
          {query.data.items.map((exam) => (
            <li key={exam.id}>
              <Link to={`/exames/${exam.id}`} className="flex flex-col gap-1 px-3 py-2.5 hover:bg-muted/50 sm:flex-row sm:items-center sm:justify-between">
                <span>
                  <span className="block text-sm font-medium text-primary">{EXAM_TYPE_LABELS[exam.examType]}</span>
                  <span className="block text-xs text-muted-foreground tabular-nums">{formatDate(exam.scheduledDate)}</span>
                </span>
                <ExamStatusBadge status={exam.status} />
              </Link>
            </li>
          ))}
          {query.data.totalItems > query.data.items.length && (
            <li className="px-3 py-2 text-sm">
              <Link to={`/exames?funcionario=${employeeId}`} className="text-primary hover:underline">Ver todos os {query.data.totalItems} exames</Link>
            </li>
          )}
        </ul>
      )}
    </SectionPanel>
  )
}
