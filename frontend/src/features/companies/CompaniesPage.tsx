import { useQuery } from '@tanstack/react-query'
import { Plus, Search } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { companiesApi, type Company } from '@/api/companies'
import { DataTable } from '@/components/data/DataTable'
import { PaginationBar } from '@/components/data/PaginationBar'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { useDebouncedValue } from '@/hooks/use-debounced-value'

const PAGE_SIZE = 20

export function CompaniesPage() {
  const [params, setParams] = useSearchParams()
  const page = Number(params.get('pagina') ?? '0') || 0
  const [term, setTerm] = useState(params.get('q') ?? '')
  const debouncedTerm = useDebouncedValue(term)

  // Keep the URL in sync so searches can be shared and survive reloads.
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
    queryKey: ['companies', debouncedTerm, page],
    queryFn: ({ signal }) => companiesApi.search({ q: debouncedTerm, page, size: PAGE_SIZE }, signal),
  })

  const goToPage = (next: number) =>
    setParams((current) => {
      const updated = new URLSearchParams(current)
      updated.set('pagina', String(next))
      return updated
    })

  return (
    <>
      <PageHeader
        title="Empresas"
        description="Empresas cujos funcionários têm a saúde ocupacional gerenciada."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Empresas' }]}
        actions={
          <Button asChild size="sm">
            <Link to="/empresas/nova">
              <Plus aria-hidden="true" />
              Nova empresa
            </Link>
          </Button>
        }
      />
      <div className="relative mb-4 max-w-md">
        <Search aria-hidden="true" className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground" />
        <Input
          type="search"
          aria-label="Buscar empresas por nome ou CNPJ"
          placeholder="Buscar por nome ou CNPJ"
          className="pl-8"
          value={term}
          onChange={(event) => setTerm(event.target.value)}
        />
      </div>
      <CompaniesList query={query} hasFilter={!!debouncedTerm} onPageChange={goToPage} />
    </>
  )
}

function CompaniesList({
  query,
  hasFilter,
  onPageChange,
}: {
  query: ReturnType<typeof useQuery<Awaited<ReturnType<typeof companiesApi.search>>>>
  hasFilter: boolean
  onPageChange: (page: number) => void
}) {
  if (query.isPending) {
    return (
      <div role="status" aria-label="Carregando empresas" className="space-y-2">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    )
  }
  if (query.isError) {
    return <ErrorState title="Não foi possível carregar as empresas" message={query.error.message} onRetry={() => void query.refetch()} />
  }
  const result = query.data
  if (result.items.length === 0) {
    return hasFilter ? (
      <EmptyState title="Nenhuma empresa encontrada" description="Revise o termo de busca." />
    ) : (
      <EmptyState
        title="Nenhuma empresa cadastrada"
        description="Cadastre a primeira empresa para começar a registrar funcionários."
        action={
          <Button asChild size="sm">
            <Link to="/empresas/nova">Nova empresa</Link>
          </Button>
        }
      />
    )
  }
  return (
    <>
      <DataTable<Company>
        caption="Empresas"
        rows={result.items}
        rowKey={(company) => company.id}
        columns={[
          {
            header: 'Razão social',
            cell: (company) => (
              <Link to={`/empresas/${company.id}`} className="font-medium text-primary hover:underline">
                {company.legalName}
              </Link>
            ),
          },
          { header: 'Nome fantasia', cell: (company) => company.tradeName ?? '—' },
          { header: 'CNPJ', cell: (company) => <span className="font-mono text-xs tabular-nums">{company.cnpj}</span>, className: 'w-48' },
        ]}
        renderCard={(company) => (
          <Link to={`/empresas/${company.id}`} className="block space-y-0.5">
            <span className="block font-medium text-primary">{company.legalName}</span>
            {company.tradeName && <span className="block text-sm text-muted-foreground">{company.tradeName}</span>}
            <span className="block font-mono text-xs">{company.cnpj}</span>
          </Link>
        )}
      />
      <PaginationBar {...result} onPageChange={onPageChange} />
    </>
  )
}
