import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { toast } from 'sonner'

import { ApiError } from '@/api/client'

/**
 * Shows API validation and conflict errors next to their inputs; anything else becomes a toast.
 * Returns true when at least one field error was mapped.
 */
export function applyServerErrors<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>, fields: Array<Path<T>>): boolean {
  if (error instanceof ApiError && error.fieldErrors.length > 0) {
    let mapped = false
    for (const fieldError of error.fieldErrors) {
      const field = fields.find((name) => name === fieldError.field)
      if (field) {
        setError(field, { type: 'server', message: fieldError.message })
        mapped = true
      }
    }
    if (mapped) return true
  }
  toast.error(error instanceof Error ? error.message : 'Não foi possível salvar.')
  return false
}
