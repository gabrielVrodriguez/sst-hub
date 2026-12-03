import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'

import type { CompanyInput } from '@/api/companies'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { isValidCnpj, maskCnpjInput } from '@/lib/documents'
import { applyServerErrors } from '@/lib/form-errors'

const schema = z.object({
  legalName: z.string().trim().min(1, 'Razão social é obrigatória.').min(2, 'Razão social deve ter entre 2 e 150 caracteres.').max(150, 'Razão social deve ter entre 2 e 150 caracteres.'),
  tradeName: z.string().trim().max(150, 'Nome fantasia deve ter no máximo 150 caracteres.'),
  cnpj: z.string().trim().min(1, 'CNPJ é obrigatório.').refine(isValidCnpj, 'CNPJ inválido.'),
})

export type CompanyFormValues = z.infer<typeof schema>

interface CompanyFormProps {
  defaultValues?: Partial<CompanyFormValues>
  /** In edit mode the CNPJ is shown but cannot be changed. */
  mode: 'create' | 'edit'
  submitLabel: string
  onSubmit: (input: CompanyInput) => Promise<unknown>
  onCancel?: () => void
}

export function CompanyForm({ defaultValues, mode, submitLabel, onSubmit, onCancel }: CompanyFormProps) {
  const form = useForm<CompanyFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { legalName: '', tradeName: '', cnpj: '', ...defaultValues },
  })
  const { register, handleSubmit, setError, formState } = form
  const { errors, isSubmitting } = formState
  const cnpjField = register('cnpj')

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit({ legalName: values.legalName, tradeName: values.tradeName || undefined, cnpj: values.cnpj })
    } catch (error) {
      applyServerErrors(error, setError, ['legalName', 'tradeName', 'cnpj'])
    }
  })

  return (
    <form onSubmit={submit} noValidate className="space-y-5">
      <div className="grid gap-4 md:grid-cols-2">
        <FormField id="legalName" label="Razão social" required error={errors.legalName?.message}>
          <Input id="legalName" autoComplete="organization" aria-invalid={!!errors.legalName} {...register('legalName')} />
        </FormField>
        <FormField id="tradeName" label="Nome fantasia" error={errors.tradeName?.message}>
          <Input id="tradeName" aria-invalid={!!errors.tradeName} {...register('tradeName')} />
        </FormField>
        <FormField
          id="cnpj"
          label="CNPJ"
          required
          error={errors.cnpj?.message}
          description={mode === 'edit' ? 'O CNPJ não pode ser alterado.' : 'Numérico ou alfanumérico.'}
        >
          <Input
            id="cnpj"
            inputMode="text"
            autoCapitalize="characters"
            placeholder="00.000.000/0000-00"
            readOnly={mode === 'edit'}
            aria-invalid={!!errors.cnpj}
            {...cnpjField}
            onChange={(event) => {
              event.target.value = maskCnpjInput(event.target.value)
              void cnpjField.onChange(event)
            }}
          />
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
