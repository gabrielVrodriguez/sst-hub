import { useQuery } from '@tanstack/react-query'
import { X } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'

import { asosApi, type AsoListItem } from '@/api/asos'
import { DataTable } from '@/components/data/DataTable'
import { PaginationBar } from '@/components/data/PaginationBar'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { NativeSelect } from '@/components/form/NativeSelect'
import { PageHeader } from '@/components/layout/PageHeader'
import { ConclusionBadge } from '@/components/status/ConclusionBadge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { CompanyCombobox } from '@/features/employees/CompanyCombobox'
import { CONCLUSIONS, CONCLUSION_LABELS, EXAM_TYPE_LABELS, type ProfessionalConclusion } from '@/features/exams/labels'

const PAGE_SIZE = 20
const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

export function AsosPage() {
  const [params, setParams] = useSearchParams()
  const companyId = params.get('empresa') ? Number(params.get('empresa')) : undefined
  const conclusion = (params.get('conclusao') ?? undefined) as ProfessionalConclusion | undefined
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
    queryKey: ['asos', { companyId, conclusion, page }],
    queryFn: ({ signal }) => asosApi.search({ companyId, conclusion, page, size: PAGE_SIZE }, signal),
  })
  const hasFilter = !!(companyId || conclusion)

  return (
    <>
      <PageHeader
        title="ASOs"
        description="Atestados de Saúde Ocupacional emitidos para exames concluídos."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'ASOs' }]}
      />
      <div className="mb-4 grid gap-2 md:grid-cols-[minmax(0,18rem)_minmax(0,12rem)_auto] md:items-center">
        <CompanyCombobox id="companyFilter" value={companyId} placeholder="Todas as empresas"
          onChange={(id) => update({ empresa: id ? String(id) : undefined })} />
        <NativeSelect aria-label="Filtrar por conclusão" value={conclusion ?? ''} onChange={(event) => update({ conclusao: event.target.value || undefined })}>
          <option value="">Todas as conclusões</option>
          {CONCLUSIONS.map((value) => <option key={value} value={value}>{CONCLUSION_LABELS[value]}</option>)}
        </NativeSelect>
        {hasFilter && (
          <Button variant="ghost" size="sm" className="justify-self-start" onClick={() => setParams({})}>
            <X aria-hidden="true" />
            Limpar filtros
          </Button>
        )}
      </div>
      {query.isPending && (
        <div role="status" aria-label="Carregando ASOs" className="space-y-2">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
        </div>
      )}
      {query.isError && <ErrorState title="Não foi possível carregar os ASOs" message={query.error.message} onRetry={() => void query.refetch()} />}
      {query.data && query.data.items.length === 0 && (
        <EmptyState title={hasFilter ? 'Nenhum ASO encontrado' : 'Nenhum ASO emitido'}
          description={hasFilter ? 'Revise os filtros.' : 'Emita o ASO a partir de um exame concluído.'}
          action={<Button asChild size="sm" variant="outline"><Link to="/exames?status=COMPLETED">Ver exames concluídos</Link></Button>} />
      )}
      {query.data && query.data.items.length > 0 && (
        <>
          <DataTable<AsoListItem>
            caption="ASOs"
            rows={query.data.items}
            rowKey={(aso) => aso.id}
            columns={[
              { header: 'Emissão', cell: (aso) => <span className="tabular-nums">{dateTime.format(new Date(aso.issuedAt))}</span>, className: 'w-36' },
              {
                header: 'ASO',
                cell: (aso) => <Link to={`/asos/${aso.id}`} className="font-medium text-primary hover:underline">nº {aso.id}</Link>,
                className: 'w-20',
              },
              { header: 'Funcionário', cell: (aso) => aso.employeeName },
              { header: 'Empresa', cell: (aso) => aso.companyLegalName },
              { header: 'Exame', cell: (aso) => EXAM_TYPE_LABELS[aso.examType] },
              { header: 'Conclusão', cell: (aso) => <ConclusionBadge conclusion={aso.conclusion} />, className: 'w-28' },
            ]}
            renderCard={(aso) => (
              <Link to={`/asos/${aso.id}`} className="block space-y-1">
                <span className="flex items-center justify-between gap-2">
                  <span className="font-medium text-primary">ASO nº {aso.id}</span>
                  <ConclusionBadge conclusion={aso.conclusion} />
                </span>
                <span className="block text-sm">{aso.employeeName}</span>
                <span className="block text-sm text-muted-foreground">{aso.companyLegalName} · {EXAM_TYPE_LABELS[aso.examType]}</span>
                <span className="block text-sm tabular-nums">{dateTime.format(new Date(aso.issuedAt))}</span>
              </Link>
            )}
          />
          <PaginationBar {...query.data} onPageChange={(next) => update({ pagina: String(next) }, false)} />
        </>
      )}
    </>
  )
}
