import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { toast } from 'sonner'

import { employeesApi, type EmployeeInput } from '@/api/employees'
import { ErrorState } from '@/components/feedback/ErrorState'
import { RecordChip, RecordHeader } from '@/components/layout/RecordHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Detail } from '@/features/companies/CompanyDetailPage'
import { formatDate } from '@/lib/dates'
import { EmployeeExams } from './EmployeeExams'
import { EmployeeForm } from './EmployeeForm'

export function EmployeeDetailPage() {
  const id = Number(useParams().id)
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState(false)
  const query = useQuery({ queryKey: ['employee', id], queryFn: ({ signal }) => employeesApi.get(id, signal) })
  const update = useMutation({
    mutationFn: (input: EmployeeInput) => employeesApi.update(id, input),
    onSuccess: async (employee) => {
      queryClient.setQueryData(['employee', id], employee)
      await queryClient.invalidateQueries({ queryKey: ['employees'] })
      toast.success('Funcionário atualizado.')
      setEditing(false)
    },
  })

  const employee = query.data
  const title = employee?.fullName ?? 'Funcionário'

  return (
    <>
      <RecordHeader
        eyebrow="Funcionário"
        title={title}
        code={`#${id}`}
        backTo="/funcionarios"
        backLabel="Voltar para funcionários"
        chips={employee && (
          <>
            <RecordChip label="Empresa">{employee.companyLegalName}</RecordChip>
            <RecordChip label="Cargo">{employee.jobTitle}</RecordChip>
            <RecordChip label="Setor">{employee.department}</RecordChip>
          </>
        )}
        actions={
          employee &&
          !editing && (
            <Button size="sm" onClick={() => setEditing(true)}>
              <Pencil aria-hidden="true" />
              Editar
            </Button>
          )
        }
      />
      {query.isPending && <Skeleton className="h-48 w-full" />}
      {query.isError && <ErrorState title="Não foi possível carregar o funcionário" message={query.error.message} onRetry={() => void query.refetch()} />}
      {employee &&
        (editing ? (
          <SectionPanel title="Editar funcionário">
            <EmployeeForm
              mode="edit"
              submitLabel="Salvar alterações"
              defaultValues={{
                companyId: employee.companyId,
                cpf: employee.cpf,
                fullName: employee.fullName,
                birthDate: employee.birthDate,
                admissionDate: employee.admissionDate,
                jobTitle: employee.jobTitle,
                department: employee.department,
                registrationNumber: employee.registrationNumber ?? '',
              }}
              onSubmit={update.mutateAsync}
              onCancel={() => setEditing(false)}
            />
          </SectionPanel>
        ) : (
          <SectionPanel title="Dados do funcionário">
            <dl className="grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-3">
              <Detail
                label="Empresa"
                value={
                  <Link to={`/empresas/${employee.companyId}`} className="text-primary hover:underline">
                    {employee.companyLegalName}
                  </Link>
                }
              />
              <Detail label="CPF" value={<span className="font-mono">{employee.cpf}</span>} />
              <Detail label="Matrícula" value={employee.registrationNumber ?? '—'} />
              <Detail label="Data de nascimento" value={formatDate(employee.birthDate)} />
              <Detail label="Data de admissão" value={formatDate(employee.admissionDate)} />
              <Detail label="Cargo / setor" value={`${employee.jobTitle} · ${employee.department}`} />
            </dl>
          </SectionPanel>
        ))}
      {employee && !editing && (
        <div className="mt-4">
          <EmployeeExams employeeId={employee.id} />
        </div>
      )}
    </>
  )
}
