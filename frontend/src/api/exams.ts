import type { ExamStatus, ExamType } from '@/features/exams/labels'
import { apiRequest, queryString, type PageResponse } from './client'

export interface ExamListItem {
  id: number
  employeeId: number
  employeeName: string
  companyId: number
  companyLegalName: string
  examType: ExamType
  scheduledDate: string
  status: ExamStatus
  clinicReference?: string
}

export interface ExamHistoryEntry {
  fromStatus?: ExamStatus
  toStatus: ExamStatus
  /** ISO-8601 UTC instant */
  changedAt: string
  note?: string
}

export interface Exam extends ExamListItem {
  /** Optimistic-locking version; every action must send the version that was loaded. */
  version: number
  cancellationReason?: string
  history: ExamHistoryEntry[]
}

export interface ScheduleExamInput {
  employeeId?: number
  examType?: ExamType
  scheduledDate: string
  clinicReference?: string
}

export interface ExamSearchParams {
  employeeId?: number
  companyId?: number
  status?: ExamStatus
  type?: ExamType
  page?: number
  size?: number
}

export const examsApi = {
  search: (params: ExamSearchParams, signal?: AbortSignal) =>
    apiRequest<PageResponse<ExamListItem>>(`/exams${queryString({ ...params })}`, { signal }),
  get: (id: number, signal?: AbortSignal) => apiRequest<Exam>(`/exams/${id}`, { signal }),
  schedule: (input: ScheduleExamInput) => apiRequest<Exam>('/exams', { method: 'POST', body: input }),
  markPerformed: (id: number, version: number) => apiRequest<Exam>(`/exams/${id}/performed`, { method: 'POST', body: { version } }),
  reschedule: (id: number, version: number, scheduledDate: string) =>
    apiRequest<Exam>(`/exams/${id}/reschedule`, { method: 'POST', body: { version, scheduledDate } }),
  cancel: (id: number, version: number, reason: string) =>
    apiRequest<Exam>(`/exams/${id}/cancel`, { method: 'POST', body: { version, reason } }),
  assignClinicReference: (id: number, version: number, clinicReference: string) =>
    apiRequest<Exam>(`/exams/${id}/clinic-reference`, { method: 'PUT', body: { version, clinicReference } }),
}
