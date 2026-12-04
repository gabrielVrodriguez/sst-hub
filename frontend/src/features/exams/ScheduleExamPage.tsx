import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Controller, useForm } from 'react-hook-form'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { z } from 'zod'

import { examsApi } from '@/api/exams'
import { FormField } from '@/components/form/FormField'
import { SelectField } from '@/components/form/SelectField'
import { DatePicker } from '@/components/form/DatePicker'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { todayIso } from '@/lib/dates'
import { applyServerErrors } from '@/lib/form-errors'
import { EmployeeCombobox } from './EmployeeCombobox'
import { EXAM_TYPES, EXAM_TYPE_LABELS } from './labels'

const schema = z.object({
  employeeId: z.number({ message: 'Funcionário é obrigatório.' }),
  examType: z.enum(EXAM_TYPES, { message: 'Tipo de exame é obrigatório.' }),
  scheduledDate: z
    .string()
    .min(1, 'Data do exame é obrigatória.')
    .refine((value) => value >= todayIso(), 'A data do exame não pode estar no passado.'),
  clinicReference: z.string().trim().max(30, 'Protocolo da clínica deve ter no máximo 30 caracteres.'),
})

type ScheduleExamValues = z.infer<typeof schema>

export function ScheduleExamPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const presetEmployee = params.get('funcionario') ? Number(params.get('funcionario')) : undefined
  const { register, control, handleSubmit, setError, formState } = useForm<ScheduleExamValues>({
    resolver: zodResolver(schema),
    defaultValues: { employeeId: presetEmployee, scheduledDate: '', clinicReference: '' },
  })
  const { errors, isSubmitting } = formState
  const schedule = useMutation({
    mutationFn: examsApi.schedule,
    onSuccess: async (exam) => {
      await queryClient.invalidateQueries({ queryKey: ['exams'] })
      toast.success('Exame agendado.')
      navigate(`/exames/${exam.id}`)
    },
  })

  const submit = handleSubmit(async (values) => {
    try {
      await schedule.mutateAsync({ ...values, clinicReference: values.clinicReference || undefined })
    } catch (error) {
      applyServerErrors(error, setError, ['employeeId', 'examType', 'scheduledDate', 'clinicReference'])
    }
  })

  return (
    <>
      <PageHeader title="Agendar exame" breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Exames', to: '/exames' }, { label: 'Agendar exame' }]} />
      <SectionPanel title="Dados do exame" description="Campos marcados com * são obrigatórios.">
        <form onSubmit={submit} noValidate className="space-y-5">
          <div className="grid gap-4 md:grid-cols-2">
            <FormField id="employeeId" label="Funcionário" required error={errors.employeeId?.message}>
              <Controller control={control} name="employeeId"
                render={({ field }) => <EmployeeCombobox id="employeeId" value={field.value} onChange={field.onChange} invalid={!!errors.employeeId} />} />
            </FormField>
            <FormField id="examType" label="Tipo de exame" required error={errors.examType?.message}>
              <Controller control={control} name="examType"
                render={({ field }) => (
                  <SelectField id="examType" value={field.value ?? ''} onValueChange={field.onChange} invalid={!!errors.examType}
                    placeholder="Selecione o tipo" options={EXAM_TYPES.map((value) => ({ value, label: EXAM_TYPE_LABELS[value] }))} />
                )} />
            </FormField>
            <FormField id="scheduledDate" label="Data do exame" required error={errors.scheduledDate?.message}>
              <Controller control={control} name="scheduledDate"
                render={({ field }) => <DatePicker id="scheduledDate" value={field.value} onChange={field.onChange} min={todayIso()} invalid={!!errors.scheduledDate} />} />
            </FormField>
            <FormField id="clinicReference" label="Protocolo da clínica" error={errors.clinicReference?.message}
              description="Número do atendimento na clínica; usado para buscar o resultado.">
              <Input id="clinicReference" autoCapitalize="characters" aria-invalid={!!errors.clinicReference} {...register('clinicReference')} />
            </FormField>
          </div>
          <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            <Button type="button" variant="outline" onClick={() => navigate(-1)}>Cancelar</Button>
            <Button type="submit" disabled={isSubmitting}>{isSubmitting ? 'Salvando…' : 'Agendar exame'}</Button>
          </div>
        </form>
      </SectionPanel>
    </>
  )
}
