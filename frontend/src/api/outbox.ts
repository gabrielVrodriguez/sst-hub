import type { OutboxEventStatus, TargetMode } from '@/features/outbox/labels'
import { apiRequest, queryString, type PageResponse } from './client'

export interface OutboxEvent {
  eventId: string
  eventType: string
  aggregateType: string
  aggregateId: number
  status: OutboxEventStatus
  attempts: number
  lastError?: string
  /** ISO-8601 UTC instants */
  createdAt: string
  nextAttemptAt?: string
  processedAt?: string
}

export type OutboxSummary = Record<OutboxEventStatus | 'TOTAL', number>

export interface TargetStatus {
  mode: TargetMode
  /** Distinct events received (one receipt per event id). */
  received: number
  /** Repeated deliveries recognized by event id and not applied again. */
  duplicatesIgnored: number
}

export const outboxApi = {
  search: (params: { status?: OutboxEventStatus; page?: number; size?: number }, signal?: AbortSignal) =>
    apiRequest<PageResponse<OutboxEvent>>(`/outbox${queryString({ ...params })}`, { signal }),
  summary: (signal?: AbortSignal) => apiRequest<OutboxSummary>('/outbox/summary', { signal }),
  /** Only FAILED events (409 INVALID_STATE_TRANSITION otherwise). */
  retry: (eventId: string) => apiRequest<OutboxEvent>(`/outbox/${eventId}/retry`, { method: 'POST' }),
  target: (signal?: AbortSignal) => apiRequest<TargetStatus>('/outbox/target', { signal }),
  changeTarget: (mode: TargetMode) => apiRequest<TargetStatus>('/outbox/target', { method: 'PUT', body: { mode } }),
}
