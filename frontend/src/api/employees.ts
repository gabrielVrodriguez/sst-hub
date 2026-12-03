import { apiRequest, queryString, type PageResponse } from './client'

export interface EmployeeListItem {
  id: number
  fullName: string
  /** Masked: ***.000.000-** */
  maskedCpf: string
  companyId: number
  companyLegalName: string
  jobTitle: string
  department: string
  registrationNumber?: string
  admissionDate: string
}

export interface Employee {
  id: number
  companyId: number
  companyLegalName: string
  fullName: string
  /** Full, formatted: 000.000.000-00 (detail only) */
  cpf: string
  birthDate: string
  admissionDate: string
  jobTitle: string
  department: string
  registrationNumber?: string
}

export interface EmployeeInput {
  companyId?: number
  cpf?: string
  fullName: string
  birthDate: string
  admissionDate: string
  jobTitle: string
  department: string
  registrationNumber?: string
}

export const employeesApi = {
  search: (params: { companyId?: number; q?: string; page?: number; size?: number }, signal?: AbortSignal) =>
    apiRequest<PageResponse<EmployeeListItem>>(`/employees${queryString(params)}`, { signal }),
  get: (id: number, signal?: AbortSignal) => apiRequest<Employee>(`/employees/${id}`, { signal }),
  create: (input: EmployeeInput) => apiRequest<Employee>('/employees', { method: 'POST', body: input }),
  update: (id: number, input: EmployeeInput) => apiRequest<Employee>(`/employees/${id}`, { method: 'PUT', body: input }),
}
