import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'

import type { EmployeeInput } from '@/api/employees'
import { DatePicker } from '@/components/form/DatePicker'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { addYears, todayIso } from '@/lib/dates'
import { isValidCpf, maskCpfInput } from '@/lib/documents'
import { applyServerErrors } from '@/lib/form-errors'
import { CompanyCombobox } from './CompanyCombobox'

/** Minimum legal working age on the admission date (mirrors the backend rule). */
export const MINIMUM_ADMISSION_AGE = 14
const CURRENT_YEAR = new Date().getFullYear()

const schema = z
  .object({
    companyId: z.number({ message: 'Empresa é obrigatória.' }),
    cpf: z.string().trim().min(1, 'CPF é obrigatório.').refine(isValidCpf, 'CPF inválido.'),
    fullName: z.string().trim().min(1, 'Nome completo é obrigatório.').min(3, 'Nome completo deve ter entre 3 e 150 caracteres.').max(150, 'Nome completo deve ter entre 3 e 150 caracteres.'),
    birthDate: z.string().min(1, 'Data de nascimento é obrigatória.'),
    admissionDate: z.string().min(1, 'Data de admissão é obrigatória.'),
    jobTitle: z.string().trim().min(1, 'Cargo é obrigatório.').max(100, 'Cargo deve ter no máximo 100 caracteres.'),
    department: z.string().trim().min(1, 'Setor é obrigatório.').max(100, 'Setor deve ter no máximo 100 caracteres.'),
    registrationNumber: z.string().trim().max(30, 'Matrícula deve ter no máximo 30 caracteres.'),
  })
  .superRefine((values, context) => {
    if (values.birthDate && values.birthDate >= todayIso()) {
      context.addIssue({ code: 'custom', path: ['birthDate'], message: 'Data de nascimento deve estar no passado.' })
    }
    if (values.birthDate && values.admissionDate && values.admissionDate < addYears(values.birthDate, MINIMUM_ADMISSION_AGE)) {
      context.addIssue({
        code: 'custom',
        path: ['admissionDate'],
        message: `O funcionário deve ter ao menos ${MINIMUM_ADMISSION_AGE} anos na data de admissão.`,
      })
    }
  })

export type EmployeeFormValues = z.infer<typeof schema>

interface EmployeeFormProps {
  defaultValues?: Partial<EmployeeFormValues>
  /** In edit mode the company and the CPF are shown but cannot be changed. */
  mode: 'create' | 'edit'
  submitLabel: string
  onSubmit: (input: EmployeeInput) => Promise<unknown>
  onCancel?: () => void
}

const FIELDS = ['companyId', 'cpf', 'fullName', 'birthDate', 'admissionDate', 'jobTitle', 'department', 'registrationNumber'] as const

export function EmployeeForm({ defaultValues, mode, submitLabel, onSubmit, onCancel }: EmployeeFormProps) {
  const form = useForm<EmployeeFormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      cpf: '',
      fullName: '',
      birthDate: '',
      admissionDate: '',
      jobTitle: '',
      department: '',
      registrationNumber: '',
      ...defaultValues,
    },
  })
  const { register, control, handleSubmit, setError, formState } = form
  const { errors, isSubmitting } = formState
  const cpfField = register('cpf')
  const editing = mode === 'edit'

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit({ ...values, registrationNumber: values.registrationNumber || undefined })
    } catch (error) {
      applyServerErrors(error, setError, [...FIELDS])
    }
  })

  return (
    <form onSubmit={submit} noValidate className="space-y-5">
      <div className="grid gap-4 md:grid-cols-2">
        <FormField id="companyId" label="Empresa" required error={errors.companyId?.message}
          description={editing ? 'A empresa não pode ser alterada.' : undefined}>
          <Controller
            control={control}
            name="companyId"
            render={({ field }) => (
              <CompanyCombobox id="companyId" value={field.value} onChange={field.onChange} disabled={editing} invalid={!!errors.companyId} />
            )}
          />
        </FormField>
        <FormField id="cpf" label="CPF" required error={errors.cpf?.message} description={editing ? 'O CPF não pode ser alterado.' : undefined}>
          <Input
            id="cpf"
            inputMode="numeric"
            placeholder="000.000.000-00"
            readOnly={editing}
            aria-invalid={!!errors.cpf}
            {...cpfField}
            onChange={(event) => {
              event.target.value = maskCpfInput(event.target.value)
              void cpfField.onChange(event)
            }}
          />
        </FormField>
        <FormField id="fullName" label="Nome completo" required error={errors.fullName?.message}>
          <Input id="fullName" autoComplete="off" aria-invalid={!!errors.fullName} {...register('fullName')} />
        </FormField>
        <FormField id="registrationNumber" label="Matrícula" error={errors.registrationNumber?.message}>
          <Input id="registrationNumber" aria-invalid={!!errors.registrationNumber} {...register('registrationNumber')} />
        </FormField>
        <FormField id="birthDate" label="Data de nascimento" required error={errors.birthDate?.message}>
          <Controller control={control} name="birthDate"
            render={({ field }) => (
              <DatePicker id="birthDate" value={field.value} onChange={field.onChange} max={todayIso()} invalid={!!errors.birthDate}
                yearRange={{ from: CURRENT_YEAR - 100, to: CURRENT_YEAR }} />
            )} />
        </FormField>
        <FormField id="admissionDate" label="Data de admissão" required error={errors.admissionDate?.message}
          description="Pode ser futura (exame admissional antes da admissão).">
          <Controller control={control} name="admissionDate"
            render={({ field }) => (
              <DatePicker id="admissionDate" value={field.value} onChange={field.onChange} invalid={!!errors.admissionDate}
                yearRange={{ from: CURRENT_YEAR - 60, to: CURRENT_YEAR + 1 }} />
            )} />
        </FormField>
        <FormField id="jobTitle" label="Cargo" required error={errors.jobTitle?.message}>
          <Input id="jobTitle" aria-invalid={!!errors.jobTitle} {...register('jobTitle')} />
        </FormField>
        <FormField id="department" label="Setor" required error={errors.department?.message}>
          <Input id="department" aria-invalid={!!errors.department} {...register('department')} />
        </FormField>
      </div>
      <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        {onCancel && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancelar
          </Button>
        )}
        <Button type="submit" disabled={isSubmitting}>
          {isSubmitting ? 'Salvando…' : submitLabel}
        </Button>
      </div>
    </form>
  )
}
