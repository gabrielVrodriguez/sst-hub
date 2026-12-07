import { useQuery } from '@tanstack/react-query'
import { ClipboardList } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link, useParams } from 'react-router-dom'

import { asosApi, type Aso, type AsoEvent } from '@/api/asos'
import { ErrorState } from '@/components/feedback/ErrorState'
import { RecordChip, RecordHeader } from '@/components/layout/RecordHeader'
import { SectionNav, type SectionLink } from '@/components/layout/SectionNav'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { ConclusionBadge } from '@/components/status/ConclusionBadge'
import { EventStatusBadge } from '@/components/status/EventStatusBadge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Detail } from '@/features/companies/CompanyDetailPage'
import { EXAM_TYPE_LABELS } from '@/features/exams/labels'
import { ACTIVE_STATUSES, EVENT_TYPE_LABELS } from '@/features/outbox/labels'
import { formatDate } from '@/lib/dates'

const REFRESH_MS = 2000
const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
const formatInstant = (iso: string) => dateTime.format(new Date(iso))

export function AsoDetailPage() {
  const id = Number(useParams().id)
  const query = useQuery({
    queryKey: ['aso', id],
    queryFn: ({ signal }) => asosApi.get(id, signal),
    // Follow the integration event live until the dispatcher settles it.
    refetchInterval: (current) => (current.state.data?.event && ACTIVE_STATUSES.includes(current.state.data.event.status) ? REFRESH_MS : false),
  })
  const aso = query.data

  return (
    <>
      <RecordHeader
        eyebrow="Atestado de Saúde Ocupacional"
        title={aso?.employeeName ?? `ASO nº ${id}`}
        code={`ASO nº ${id}`}
        backTo="/asos"
        backLabel="Voltar para ASOs"
        chips={aso && (
          <>
            <ConclusionBadge conclusion={aso.conclusion} />
            <RecordChip label="Empresa">{aso.companyLegalName}</RecordChip>
            <RecordChip label="Exame">{EXAM_TYPE_LABELS[aso.examType]}</RecordChip>
            <RecordChip label="Emitido em">{formatInstant(aso.issuedAt)}</RecordChip>
          </>
        )}
        actions={aso && (
          <Button asChild size="sm" variant="outline">
            <Link to={`/exames/${aso.examId}`}><ClipboardList aria-hidden="true" />Ver exame</Link>
          </Button>
        )}
      />
      {query.isPending && <Skeleton className="h-64 w-full" />}
      {query.isError && <ErrorState title="Não foi possível carregar o ASO" message={query.error.message} onRetry={() => void query.refetch()} />}
      {aso && (
        <div className="grid items-start gap-6 xl:grid-cols-[11rem_minmax(0,1fr)]">
          <SectionNav sections={ASO_SECTIONS} />
          <div className="max-w-5xl space-y-4">
          <AsoDocument aso={aso} />
          <SectionPanel id="integracao" title="Integração" description="Evento enviado aos sistemas integrados a partir do Outbox.">
            {aso.event ? <EventDetails event={aso.event} /> : <p className="text-sm text-muted-foreground">Sem evento de integração.</p>}
            <Link to="/integracao" className="mt-4 inline-block text-sm text-primary hover:underline">Ver todos os eventos</Link>
          </SectionPanel>
          </div>
        </div>
      )}
    </>
  )
}

const ASO_SECTIONS: SectionLink[] = [
  { id: 'empregador', label: 'Empregador' },
  { id: 'trabalhador', label: 'Trabalhador' },
  { id: 'exame', label: 'Exame' },
  { id: 'conclusao', label: 'Conclusão' },
  { id: 'integracao', label: 'Integração' },
]

function Section({ id, title, children }: { id: string; title: string; children: ReactNode }) {
  return (
    <section id={id} aria-label={title} className="scroll-mt-32 space-y-3 border-t pt-5 first:border-t-0 first:pt-0">
      <h2 className="text-base font-semibold text-title">{title}</h2>
      <dl className="grid gap-4 text-sm sm:grid-cols-2">{children}</dl>
    </section>
  )
}

/** The certificate itself: what it attests, as of its issuance. */
function AsoDocument({ aso }: { aso: Aso }) {
  return (
    <SectionPanel title="Atestado de Saúde Ocupacional" description={`Emitido em ${formatInstant(aso.issuedAt)}. Dados registrados na emissão.`}>
      <div className="space-y-4">
        <Section id="empregador" title="Empregador">
          <Detail label="Razão social" value={<Link to={`/empresas/${aso.companyId}`} className="text-primary hover:underline">{aso.companyLegalName}</Link>} />
          <Detail label="CNPJ" value={<span className="tabular-nums">{aso.companyCnpj}</span>} />
        </Section>
        <Section id="trabalhador" title="Trabalhador">
          <Detail label="Nome" value={<Link to={`/funcionarios/${aso.employeeId}`} className="text-primary hover:underline">{aso.employeeName}</Link>} />
          <Detail label="Cargo" value={aso.jobTitle} />
          <Detail label="Setor" value={aso.department} />
        </Section>
        <Section id="exame" title="Exame">
          <Detail label="Tipo" value={EXAM_TYPE_LABELS[aso.examType]} />
          <Detail label="Data do exame" value={formatDate(aso.examDate)} />
          <Detail label="Protocolo da clínica" value={aso.clinicReference} />
          <Detail label="Data do resultado" value={formatInstant(aso.resultAt)} />
        </Section>
        <Section id="conclusao" title="Conclusão">
          <Detail label="Parecer" value={<ConclusionBadge conclusion={aso.conclusion} />} />
          <Detail label="Profissional responsável" value={aso.professionalId} />
        </Section>
      </div>
    </SectionPanel>
  )
}

function EventDetails({ event }: { event: AsoEvent }) {
  return (
    <dl className="grid gap-4 text-sm">
      <Detail label="Status" value={<EventStatusBadge status={event.status} />} />
      <Detail label="Evento" value={EVENT_TYPE_LABELS[event.eventType] ?? event.eventType} />
      <Detail label="Identificador" value={<code className="font-mono text-xs break-all">{event.eventId}</code>} />
      <Detail label="Tentativas" value={<span className="tabular-nums">{event.attempts}</span>} />
      <Detail label="Registrado em" value={formatInstant(event.createdAt)} />
      {event.status === 'PENDING' && event.attempts > 0 && event.nextAttemptAt && (
        <Detail label="Próxima tentativa" value={formatInstant(event.nextAttemptAt)} />
      )}
      {event.processedAt && <Detail label="Processado em" value={formatInstant(event.processedAt)} />}
      {event.lastError && <Detail label="Último erro" value={event.lastError} />}
    </dl>
  )
}
