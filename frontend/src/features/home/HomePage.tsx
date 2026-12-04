import { useQuery } from '@tanstack/react-query'
import { Activity, Building2, FileCheck2, FlaskConical, Plus, Users } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { asosApi } from '@/api/asos'
import { companiesApi } from '@/api/companies'
import { employeesApi } from '@/api/employees'
import { examsApi } from '@/api/exams'
import { outboxApi, type OutboxSummary } from '@/api/outbox'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { ConclusionBadge } from '@/components/status/ConclusionBadge'
import { EventStatusBadge } from '@/components/status/EventStatusBadge'
import { ExamStatusBadge } from '@/components/status/ExamStatusBadge'
import { Button } from '@/components/ui/button'
import { useDemoMode } from '@/demo/demo-context'
import { CONCLUSIONS, CONCLUSION_LABELS, EXAM_STATUSES, EXAM_STATUS_LABELS, type ExamStatus, type ProfessionalConclusion } from '@/features/exams/labels'
import { OUTBOX_STATUSES, OUTBOX_STATUS_LABELS } from '@/features/outbox/labels'

const REFRESH_MS = 10000

interface Overview {
  companies: number
  employees: number
  exams: Record<ExamStatus, number>
  asos: number
  asosByConclusion: Record<ProfessionalConclusion, number>
  events: OutboxSummary
}

/** Counts come from the existing list endpoints (size=1, reading totalItems) and the outbox summary. */
async function loadOverview(signal?: AbortSignal): Promise<Overview> {
  const total = (page: Promise<{ totalItems: number }>) => page.then((result) => result.totalItems)
  const [companies, employees, asos, events, ...rest] = await Promise.all([
    total(companiesApi.search({ size: 1 }, signal)),
    total(employeesApi.search({ size: 1 }, signal)),
    total(asosApi.search({ size: 1 }, signal)),
    outboxApi.summary(signal),
    ...EXAM_STATUSES.map((status) => total(examsApi.search({ status, size: 1 }, signal))),
    ...CONCLUSIONS.map((conclusion) => total(asosApi.search({ conclusion, size: 1 }, signal))),
  ])
  const counts = rest as number[]
  return {
    companies: companies as number,
    employees: employees as number,
    asos: asos as number,
    events: events as OutboxSummary,
    exams: Object.fromEntries(EXAM_STATUSES.map((status, index) => [status, counts[index]])) as Record<ExamStatus, number>,
    asosByConclusion: Object.fromEntries(CONCLUSIONS.map((conclusion, index) => [conclusion, counts[EXAM_STATUSES.length + index]])) as Record<ProfessionalConclusion, number>,
  }
}

export function HomePage() {
  const query = useQuery({ queryKey: ['overview'], queryFn: ({ signal }) => loadOverview(signal), refetchInterval: REFRESH_MS })
  const data = query.data
  const demo = useDemoMode()
  const empty = !demo.active && data?.companies === 0

  return (
    <>
      <PageHeader
        title="Visão geral"
        description="Situação atual do fluxo: cadastros, exames, ASOs e eventos de integração."
        breadcrumbs={[{ label: 'Início' }]}
        actions={
          <Button asChild size="sm" variant="outline">
            <Link to="/status"><Activity aria-hidden="true" />Status do sistema</Link>
          </Button>
        }
      />
      {query.isError && <ErrorState title="Não foi possível carregar a visão geral" message={query.error.message} onRetry={() => void query.refetch()} />}
      {empty && (
        <div className="mb-4">
          <SectionPanel title="Comece por aqui" description="O sistema ainda não tem dados. Cadastre a primeira empresa ou explore uma demonstração com dados fictícios.">
            <div className="flex flex-col gap-2 sm:flex-row">
              <Button asChild size="sm"><Link to="/empresas/nova"><Plus aria-hidden="true" />Cadastrar empresa</Link></Button>
              <Button size="sm" variant="outline" onClick={demo.enter}><FlaskConical aria-hidden="true" />Ver demonstração</Button>
            </div>
          </SectionPanel>
        </div>
      )}
      <div className="grid gap-4 lg:grid-cols-2">
        <SectionPanel title="Cadastros">
          <ul className="grid grid-cols-2 gap-2" aria-label="Cadastros">
            <Counter to="/empresas" label="Empresas" value={data?.companies} badge={<Label icon={<Building2 aria-hidden="true" className="size-4" />} text="Empresas" />} />
            <Counter to="/funcionarios" label="Funcionários" value={data?.employees} badge={<Label icon={<Users aria-hidden="true" className="size-4" />} text="Funcionários" />} />
          </ul>
        </SectionPanel>
        <SectionPanel title="ASOs emitidos">
          <ul className="grid grid-cols-3 gap-2" aria-label="ASOs emitidos">
            <Counter to="/asos" label="ASOs" value={data?.asos} badge={<Label icon={<FileCheck2 aria-hidden="true" className="size-4" />} text="Total" />} />
            {CONCLUSIONS.map((conclusion) => (
              <Counter key={conclusion} to={`/asos?conclusao=${conclusion}`} label={`ASOs ${CONCLUSION_LABELS[conclusion]}`}
                value={data?.asosByConclusion[conclusion]} badge={<ConclusionBadge conclusion={conclusion} />} />
            ))}
          </ul>
        </SectionPanel>
        <SectionPanel title="Exames por status">
          <ul className="grid grid-cols-2 gap-2" aria-label="Exames por status">
            {EXAM_STATUSES.map((status) => (
              <Counter key={status} to={`/exames?status=${status}`} label={`Exames ${EXAM_STATUS_LABELS[status]}`}
                value={data?.exams[status]} badge={<ExamStatusBadge status={status} />} />
            ))}
          </ul>
        </SectionPanel>
        <SectionPanel title="Eventos de integração">
          <ul className="grid grid-cols-2 gap-2" aria-label="Eventos de integração">
            {OUTBOX_STATUSES.map((status) => (
              <Counter key={status} to={`/integracao?status=${status}`} label={`Eventos ${OUTBOX_STATUS_LABELS[status]}`}
                value={data?.events[status]} badge={<EventStatusBadge status={status} />} />
            ))}
          </ul>
        </SectionPanel>
      </div>
      <div className="mt-4">
        <SectionPanel title="Fluxo operacional" description="Etapas que o SST Hub coordena, sempre com dados sintéticos.">
          <ol className="grid gap-x-6 gap-y-1 pl-5 text-sm sm:grid-cols-2 list-decimal">
            <li>Cadastro de empresas e funcionários</li>
            <li>Agendamento e realização do exame</li>
            <li>Resultado da clínica via integração SOAP</li>
            <li>Emissão do ASO com evento no Outbox (mesma transação)</li>
            <li>Entrega do evento ao S-2220 simulado, com retentativas</li>
          </ol>
        </SectionPanel>
      </div>
    </>
  )
}

function Label({ icon, text }: { icon: ReactNode; text: string }) {
  return <span className="inline-flex items-center gap-1.5 text-sm font-medium text-muted-foreground">{icon}{text}</span>
}

/** A count linking to its filtered list. */
function Counter({ to, label, value, badge }: { to: string; label: string; value?: number; badge: ReactNode }) {
  return (
    <li>
      <Link to={to} aria-label={`${label}: ${value ?? 'carregando'}`}
        className="flex h-full min-w-0 flex-col items-start gap-1.5 rounded-md border p-3 transition-colors hover:bg-accent focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none">
        {/* Long status labels wrap inside narrow cards instead of overflowing them. */}
        <span className="max-w-full [&>*]:h-auto [&>*]:max-w-full [&>*]:whitespace-normal">{badge}</span>
        <span className="text-2xl font-semibold tabular-nums">{value ?? '—'}</span>
      </Link>
    </li>
  )
}
