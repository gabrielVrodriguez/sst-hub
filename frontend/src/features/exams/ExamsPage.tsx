import { useQuery } from '@tanstack/react-query'
import { Plus, X } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'

import { examsApi, type ExamListItem } from '@/api/exams'
import { DataTable } from '@/components/data/DataTable'
import { PaginationBar } from '@/components/data/PaginationBar'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { SelectField } from '@/components/form/SelectField'
import { PageHeader } from '@/components/layout/PageHeader'
import { ExamStatusBadge } from '@/components/status/ExamStatusBadge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDate } from '@/lib/dates'
import { CompanyCombobox } from '@/features/employees/CompanyCombobox'
import { EmployeeCombobox } from './EmployeeCombobox'
import { EXAM_STATUSES, EXAM_STATUS_LABELS, EXAM_TYPES, EXAM_TYPE_LABELS, type ExamStatus, type ExamType } from './labels'

const PAGE_SIZE = 20

export function ExamsPage() {
  const [params, setParams] = useSearchParams()
  const status = (params.get('status') ?? undefined) as ExamStatus | undefined
  const type = (params.get('tipo') ?? undefined) as ExamType | undefined
  const companyId = params.get('empresa') ? Number(params.get('empresa')) : undefined
  const employeeId = params.get('funcionario') ? Number(params.get('funcionario')) : undefined
  const page = Number(params.get('pagina') ?? '0') || 0

  const update = (changes: Record<string, string | undefined>, resetPage = true) =>
    setParams((current) => {
      const next = new URLSearchParams(current)
      for (const [key, value] of Object.entries(changes)) {
        if (value) next.set(key, value)
        else next.delete(key)
      }
      if (resetPage) next.delete('pagina')
      return next
    })

  const query = useQuery({
    queryKey: ['exams', { status, type, companyId, employeeId, page }],
    queryFn: ({ signal }) => examsApi.search({ status, type, companyId, employeeId, page, size: PAGE_SIZE }, signal),
  })
  const hasFilter = !!(status || type || companyId || employeeId)
  const scheduleLink = employeeId ? `/exames/novo?funcionario=${employeeId}` : '/exames/novo'

  return (
    <>
      <PageHeader
        title="Exames"
        description="Exames ocupacionais agendados, aguardando resultado, concluídos e cancelados."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Exames' }]}
        actions={
          <Button asChild size="sm">
            <Link to={scheduleLink}>
              <Plus aria-hidden="true" />
              Agendar exame
            </Link>
          </Button>
        }
      />
      <div className="mb-4 grid gap-2 md:grid-cols-2 md:items-center xl:grid-cols-[minmax(0,16rem)_minmax(0,16rem)_minmax(0,12rem)_minmax(0,14rem)_auto]">
        <CompanyCombobox id="companyFilter" value={companyId} placeholder="Todas as empresas"
          onChange={(id) => update({ empresa: id ? String(id) : undefined, funcionario: undefined })} />
        <EmployeeCombobox id="employeeFilter" value={employeeId} placeholder="Todos os funcionários" companyId={companyId}
          onChange={(id) => update({ funcionario: id ? String(id) : undefined })} />
        <SelectField aria-label="Filtrar por status" value={status ?? ''} onValueChange={(value) => update({ status: value || undefined })}
          emptyLabel="Todos os status" options={EXAM_STATUSES.map((value) => ({ value, label: EXAM_STATUS_LABELS[value] }))} />
        <SelectField aria-label="Filtrar por tipo" value={type ?? ''} onValueChange={(value) => update({ tipo: value || undefined })}
          emptyLabel="Todos os tipos" options={EXAM_TYPES.map((value) => ({ value, label: EXAM_TYPE_LABELS[value] }))} />
        {hasFilter && (
          <Button variant="ghost" size="sm" className="justify-self-start" onClick={() => setParams({})}>
            <X aria-hidden="true" />
            Limpar filtros
          </Button>
        )}
      </div>
      {query.isPending && (
        <div role="status" aria-label="Carregando exames" className="space-y-2">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
        </div>
      )}
      {query.isError && <ErrorState title="Não foi possível carregar os exames" message={query.error.message} onRetry={() => void query.refetch()} />}
      {query.data && query.data.items.length === 0 && (
        <EmptyState title={hasFilter ? 'Nenhum exame encontrado' : 'Nenhum exame agendado'}
          description={hasFilter ? 'Revise os filtros.' : undefined}
          action={<Button asChild size="sm"><Link to={scheduleLink}>Agendar exame</Link></Button>} />
      )}
      {query.data && query.data.items.length > 0 && (
        <>
          <DataTable<ExamListItem>
            caption="Exames"
            rows={query.data.items}
            rowKey={(exam) => exam.id}
            columns={[
              { header: 'Data', cell: (exam) => <span className="tabular-nums">{formatDate(exam.scheduledDate)}</span>, className: 'w-28' },
              {
                header: 'Exame',
                cell: (exam) => (
                  <Link to={`/exames/${exam.id}`} className="font-medium text-primary hover:underline">
                    {EXAM_TYPE_LABELS[exam.examType]}
                  </Link>
                ),
              },
              { header: 'Funcionário', cell: (exam) => exam.employeeName },
              { header: 'Empresa', cell: (exam) => exam.companyLegalName },
              { header: 'Protocolo', cell: (exam) => exam.clinicReference ?? '—', className: 'w-32' },
              { header: 'Status', cell: (exam) => <ExamStatusBadge status={exam.status} />, className: 'w-48' },
            ]}
            renderCard={(exam) => (
              <Link to={`/exames/${exam.id}`} className="block space-y-1">
                <span className="flex items-center justify-between gap-2">
                  <span className="font-medium text-primary">{EXAM_TYPE_LABELS[exam.examType]}</span>
                  <ExamStatusBadge status={exam.status} />
                </span>
                <span className="block text-sm">{exam.employeeName}</span>
                <span className="block text-sm text-muted-foreground">{exam.companyLegalName}</span>
                <span className="block text-sm tabular-nums">{formatDate(exam.scheduledDate)}</span>
              </Link>
            )}
          />
          <PaginationBar {...query.data} onPageChange={(next) => update({ pagina: String(next) }, false)} />
        </>
      )}
    </>
  )
}
