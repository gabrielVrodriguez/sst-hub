import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'

import { companiesApi } from '@/api/companies'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { CompanyForm } from './CompanyForm'

export function NewCompanyPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const create = useMutation({
    mutationFn: companiesApi.create,
    onSuccess: async (company) => {
      await queryClient.invalidateQueries({ queryKey: ['companies'] })
      toast.success('Empresa cadastrada.')
      navigate(`/empresas/${company.id}`)
    },
  })

  return (
    <>
      <PageHeader
        title="Nova empresa"
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Empresas', to: '/empresas' }, { label: 'Nova empresa' }]}
      />
      <SectionPanel title="Dados da empresa" description="Campos marcados com * são obrigatórios.">
        <CompanyForm mode="create" submitLabel="Cadastrar empresa" onSubmit={create.mutateAsync} onCancel={() => navigate('/empresas')} />
      </SectionPanel>
    </>
  )
}
