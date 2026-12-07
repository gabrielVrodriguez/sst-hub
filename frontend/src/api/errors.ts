/** Error body shared by every API endpoint: {code, message, fieldErrors}. */

export interface FieldError {
  field: string
  message: string
}

export interface ErrorBody {
  code?: string
  message?: string
  fieldErrors?: FieldError[]
}

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors: FieldError[]

  constructor(status: number, code: string, message: string, fieldErrors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }

  /** First message for a field, if the API reported one. */
  messageFor(field: string): string | undefined {
    return this.fieldErrors.find((error) => error.field === field)?.message
  }
}
