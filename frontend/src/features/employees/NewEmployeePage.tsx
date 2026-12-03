import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'

import { employeesApi } from '@/api/employees'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { EmployeeForm } from './EmployeeForm'

export function NewEmployeePage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const presetCompany = params.get('empresa') ? Number(params.get('empresa')) : undefined
  const create = useMutation({
    mutationFn: employeesApi.create,
    onSuccess: async (employee) => {
      await queryClient.invalidateQueries({ queryKey: ['employees'] })
      toast.success('Funcionário cadastrado.')
      navigate(`/funcionarios/${employee.id}`)
    },
  })

  return (
    <>
      <PageHeader
        title="Novo funcionário"
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Funcionários', to: '/funcionarios' }, { label: 'Novo funcionário' }]}
      />
      <SectionPanel title="Dados do funcionário" description="Campos marcados com * são obrigatórios.">
        <EmployeeForm
          mode="create"
          submitLabel="Cadastrar funcionário"
          defaultValues={presetCompany ? { companyId: presetCompany } : undefined}
          onSubmit={create.mutateAsync}
          onCancel={() => navigate(presetCompany ? `/funcionarios?empresa=${presetCompany}` : '/funcionarios')}
        />
      </SectionPanel>
    </>
  )
}
