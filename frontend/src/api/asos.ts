import type { ExamType, ProfessionalConclusion } from '@/features/exams/labels'
import type { OutboxEventStatus } from '@/features/outbox/labels'
import { apiRequest, queryString, type PageResponse } from './client'

/** Delivery state of the ASO's integration event. */
export interface AsoEvent {
  eventId: string
  eventType: string
  status: OutboxEventStatus
  attempts: number
  lastError?: string
  /** ISO-8601 UTC instant */
  createdAt: string
  nextAttemptAt?: string
  processedAt?: string
}

export interface AsoListItem {
  id: number
  examId: number
  employeeId: number
  employeeName: string
  companyId: number
  companyLegalName: string
  examType: ExamType
  examDate: string
  conclusion: ProfessionalConclusion
  /** ISO-8601 UTC instant */
  issuedAt: string
}

/** An issued ASO: a snapshot of the attested data as of its issuance. */
export interface Aso extends AsoListItem {
  jobTitle: string
  department: string
  /** Formatted CNPJ */
  companyCnpj: string
  resultAt: string
  professionalId: string
  clinicReference: string
  event?: AsoEvent
}

export interface AsoSearchParams {
  companyId?: number
  employeeId?: number
  conclusion?: ProfessionalConclusion
  page?: number
  size?: number
}

export const asosApi = {
  /** Issues the ASO of a completed exam (409 when it is not completed or already has one). */
  issue: (examId: number) => apiRequest<Aso>(`/exams/${examId}/aso`, { method: 'POST' }),
  get: (id: number, signal?: AbortSignal) => apiRequest<Aso>(`/asos/${id}`, { signal }),
  search: (params: AsoSearchParams, signal?: AbortSignal) =>
    apiRequest<PageResponse<AsoListItem>>(`/asos${queryString({ ...params })}`, { signal }),
}
