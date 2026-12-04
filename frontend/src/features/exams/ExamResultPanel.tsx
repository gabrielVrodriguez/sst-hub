import { LoaderCircle, RefreshCw } from 'lucide-react'

import type { Exam } from '@/api/exams'
import { ConclusionBadge } from '@/components/status/ConclusionBadge'
import { Button } from '@/components/ui/button'
import { Detail } from '@/features/companies/CompanyDetailPage'

const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/**
 * The clinic result: the recorded result of a completed exam, or the request action while the
 * exam awaits it (disabled, with the reason, until a clinic reference is set).
 */
export function ExamResultPanel({ exam, requesting, onRequest }: { exam: Exam; requesting: boolean; onRequest: () => void }) {
  if (exam.result) {
    return (
      <dl className="grid gap-4 text-sm sm:grid-cols-2">
        <Detail label="Conclusão" value={<ConclusionBadge conclusion={exam.result.conclusion} />} />
        <Detail label="Data do resultado" value={<time dateTime={exam.result.resultAt}>{dateTime.format(new Date(exam.result.resultAt))}</time>} />
        <Detail label="Profissional responsável" value={exam.result.professionalId} />
        <Detail label="Referência retornada" value={exam.result.externalReference} />
      </dl>
    )
  }
  const missingReference = !exam.clinicReference
  return (
    <div className="space-y-3 text-sm">
      <p className="text-muted-foreground">
        O exame foi realizado e aguarda o resultado. A clínica é consultada pelo protocolo do exame; a conclusão é registrada como a clínica a enviou.
      </p>
      <Button size="sm" onClick={onRequest} disabled={missingReference || requesting} aria-describedby={missingReference ? 'result-request-hint' : undefined}>
        {requesting ? <LoaderCircle aria-hidden="true" className="animate-spin" /> : <RefreshCw aria-hidden="true" />}
        {requesting ? 'Consultando a clínica…' : 'Buscar resultado na clínica'}
      </Button>
      {missingReference && (
        <p id="result-request-hint" className="text-muted-foreground">Informe o protocolo da clínica para buscar o resultado.</p>
      )}
    </div>
  )
}
