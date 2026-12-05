import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Users } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Link, useParams } from 'react-router-dom'
import { toast } from 'sonner'

import { companiesApi, type CompanyInput } from '@/api/companies'
import { ErrorState } from '@/components/feedback/ErrorState'
import { RecordChip, RecordHeader } from '@/components/layout/RecordHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { CompanyForm } from './CompanyForm'

export function CompanyDetailPage() {
  const id = Number(useParams().id)
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState(false)
  const query = useQuery({ queryKey: ['company', id], queryFn: ({ signal }) => companiesApi.get(id, signal) })
  const update = useMutation({
    mutationFn: (input: CompanyInput) => companiesApi.update(id, input),
    onSuccess: async (company) => {
      queryClient.setQueryData(['company', id], company)
      await queryClient.invalidateQueries({ queryKey: ['companies'] })
      toast.success('Empresa atualizada.')
      setEditing(false)
    },
  })

  const company = query.data
  const title = company?.legalName ?? 'Empresa'

  return (
    <>
      <RecordHeader
        eyebrow="Empresa"
        title={title}
        code={`#${id}`}
        backTo="/empresas"
        backLabel="Voltar para empresas"
        chips={company && (
          <>
            <RecordChip label="CNPJ">{company.cnpj}</RecordChip>
            {company.tradeName && <RecordChip label="Nome fantasia">{company.tradeName}</RecordChip>}
          </>
        )}
        actions={
          company && (
            <>
              <Button asChild variant="outline" size="sm">
                <Link to={`/funcionarios?empresa=${company.id}`}>
                  <Users aria-hidden="true" />
                  Ver funcionários
                </Link>
              </Button>
              {!editing && (
                <Button size="sm" onClick={() => setEditing(true)}>
                  <Pencil aria-hidden="true" />
                  Editar
                </Button>
              )}
            </>
          )
        }
      />
      {query.isPending && <Skeleton className="h-40 w-full" />}
      {query.isError && <ErrorState title="Não foi possível carregar a empresa" message={query.error.message} onRetry={() => void query.refetch()} />}
      {company &&
        (editing ? (
          <SectionPanel title="Editar empresa">
            <CompanyForm
              mode="edit"
              submitLabel="Salvar alterações"
              defaultValues={{ legalName: company.legalName, tradeName: company.tradeName ?? '', cnpj: company.cnpj }}
              onSubmit={update.mutateAsync}
              onCancel={() => setEditing(false)}
            />
          </SectionPanel>
        ) : (
          <SectionPanel title="Dados da empresa">
            <dl className="grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-3">
              <Detail label="Razão social" value={company.legalName} />
              <Detail label="Nome fantasia" value={company.tradeName ?? '—'} />
              <Detail label="CNPJ" value={<span className="font-mono">{company.cnpj}</span>} />
            </dl>
          </SectionPanel>
        ))}
    </>
  )
}

export function Detail({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-semibold text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 text-foreground">{value}</dd>
    </div>
  )
}
