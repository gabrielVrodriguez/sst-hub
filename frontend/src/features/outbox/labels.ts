/** pt-BR labels for integration (outbox) event codes. */

export type OutboxEventStatus = 'PENDING' | 'PROCESSING' | 'PROCESSED' | 'FAILED'

export const OUTBOX_STATUSES: OutboxEventStatus[] = ['PENDING', 'PROCESSING', 'PROCESSED', 'FAILED']

export const OUTBOX_STATUS_LABELS: Record<OutboxEventStatus, string> = {
  PENDING: 'Pendente',
  PROCESSING: 'Processando',
  PROCESSED: 'Processado',
  FAILED: 'Falhou',
}

export const EVENT_TYPE_LABELS: Record<string, string> = {
  ASO_ISSUED: 'ASO emitido',
}
