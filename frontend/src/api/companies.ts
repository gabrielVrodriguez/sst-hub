import { apiRequest, queryString, type PageResponse } from './client'

export interface Company {
  id: number
  legalName: string
  tradeName?: string
  /** Formatted: XX.XXX.XXX/XXXX-00 */
  cnpj: string
}

export interface CompanyInput {
  legalName: string
  tradeName?: string
  cnpj?: string
}

export const companiesApi = {
  search: (params: { q?: string; page?: number; size?: number }, signal?: AbortSignal) =>
    apiRequest<PageResponse<Company>>(`/companies${queryString(params)}`, { signal }),
  get: (id: number, signal?: AbortSignal) => apiRequest<Company>(`/companies/${id}`, { signal }),
  create: (input: CompanyInput) => apiRequest<Company>('/companies', { method: 'POST', body: input }),
  update: (id: number, input: CompanyInput) => apiRequest<Company>(`/companies/${id}`, { method: 'PUT', body: input }),
}
