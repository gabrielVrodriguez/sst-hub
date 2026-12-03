import { useQuery } from '@tanstack/react-query'
import { Plus, Search, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { employeesApi, type EmployeeListItem } from '@/api/employees'
import { DataTable } from '@/components/data/DataTable'
import { PaginationBar } from '@/components/data/PaginationBar'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { useDebouncedValue } from '@/hooks/use-debounced-value'
import { formatDate } from '@/lib/dates'
import { CompanyCombobox } from './CompanyCombobox'

const PAGE_SIZE = 20

export function EmployeesPage() {
  const [params, setParams] = useSearchParams()
  const companyId = params.get('empresa') ? Number(params.get('empresa')) : undefined
  const page = Number(params.get('pagina') ?? '0') || 0
  const [term, setTerm] = useState(params.get('q') ?? '')
  const debouncedTerm = useDebouncedValue(term)

  const update = (changes: Record<string, string | undefined>, resetPage = true) =>
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        for (const [key, value] of Object.entries(changes)) {
          if (value) next.set(key, value)
          else next.delete(key)
        }
        if (resetPage) next.delete('pagina')
        return next
      },
      { replace: true },
    )

  useEffect(() => {
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        if (debouncedTerm) next.set('q', debouncedTerm)
        else next.delete('q')
        if (debouncedTerm !== (current.get('q') ?? '')) next.delete('pagina')
        return next
      },
      { replace: true },
    )
  }, [debouncedTerm, setParams])

  const query = useQuery({
    queryKey: ['employees', companyId, debouncedTerm, page],
    queryFn: ({ signal }) => employeesApi.search({ companyId, q: debouncedTerm, page, size: PAGE_SIZE }, signal),
  })

  const newEmployeeLink = companyId ? `/funcionarios/novo?empresa=${companyId}` : '/funcionarios/novo'

  return (
    <>
      <PageHeader
        title="Funcionários"
        description="Funcionários das empresas atendidas. O CPF é exibido mascarado nas listas."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Funcionários' }]}
        actions={
          <Button asChild size="sm">
            <Link to={newEmployeeLink}>
              <Plus aria-hidden="true" />
              Novo funcionário
            </Link>
          </Button>
        }
      />
      <div className="mb-4 grid gap-2 md:grid-cols-[minmax(0,20rem)_minmax(0,24rem)_auto] md:items-center">
        <CompanyCombobox
          id="companyFilter"
          value={companyId}
          placeholder="Todas as empresas"
          onChange={(id) => update({ empresa: id ? String(id) : undefined })}
        />
        <div className="relative">
          <Search aria-hidden="true" className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            type="search"
            aria-label="Buscar funcionários por nome, CPF ou matrícula"
            placeholder="Buscar por nome, CPF ou matrícula"
            className="pl-8"
            value={term}
            onChange={(event) => setTerm(event.target.value)}
          />
        </div>
        {companyId && (
          <Button variant="ghost" size="sm" className="justify-self-start" onClick={() => update({ empresa: undefined })}>
            <X aria-hidden="true" />
            Limpar empresa
          </Button>
        )}
      </div>
      <EmployeesList query={query} hasFilter={!!debouncedTerm || !!companyId} newEmployeeLink={newEmployeeLink}
        onPageChange={(next) => update({ pagina: String(next) }, false)} />
    </>
  )
}

function EmployeesList({
  query,
  hasFilter,
  newEmployeeLink,
  onPageChange,
}: {
  query: ReturnType<typeof useQuery<Awaited<ReturnType<typeof employeesApi.search>>>>
  hasFilter: boolean
  newEmployeeLink: string
  onPageChange: (page: number) => void
}) {
  if (query.isPending) {
    return (
      <div role="status" aria-label="Carregando funcionários" className="space-y-2">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    )
  }
  if (query.isError) {
    return <ErrorState title="Não foi possível carregar os funcionários" message={query.error.message} onRetry={() => void query.refetch()} />
  }
  const result = query.data
  if (result.items.length === 0) {
    return (
      <EmptyState
        title={hasFilter ? 'Nenhum funcionário encontrado' : 'Nenhum funcionário cadastrado'}
        description={hasFilter ? 'Revise a empresa ou o termo de busca.' : undefined}
        action={
          <Button asChild size="sm">
            <Link to={newEmployeeLink}>Novo funcionário</Link>
          </Button>
        }
      />
    )
  }
  return (
    <>
      <DataTable<EmployeeListItem>
        caption="Funcionários"
        rows={result.items}
        rowKey={(employee) => employee.id}
        columns={[
          {
            header: 'Nome',
            cell: (employee) => (
              <Link to={`/funcionarios/${employee.id}`} className="font-medium text-primary hover:underline">
                {employee.fullName}
              </Link>
            ),
          },
          { header: 'CPF', cell: (employee) => <span className="font-mono text-xs">{employee.maskedCpf}</span>, className: 'w-36' },
          { header: 'Empresa', cell: (employee) => employee.companyLegalName },
          { header: 'Cargo', cell: (employee) => employee.jobTitle },
          { header: 'Setor', cell: (employee) => employee.department },
          { header: 'Admissão', cell: (employee) => formatDate(employee.admissionDate), className: 'w-28 tabular-nums' },
        ]}
        renderCard={(employee) => (
          <Link to={`/funcionarios/${employee.id}`} className="block space-y-0.5">
            <span className="block font-medium text-primary">{employee.fullName}</span>
            <span className="block text-sm">{employee.jobTitle} · {employee.department}</span>
            <span className="block text-sm text-muted-foreground">{employee.companyLegalName}</span>
            <span className="block font-mono text-xs">{employee.maskedCpf}</span>
          </Link>
        )}
      />
      <PaginationBar {...result} onPageChange={onPageChange} />
    </>
  )
}
