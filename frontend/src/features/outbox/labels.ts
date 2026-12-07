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

export type TargetMode = 'NORMAL' | 'UNAVAILABLE' | 'ACK_LOST'

export const TARGET_MODES: TargetMode[] = ['NORMAL', 'UNAVAILABLE', 'ACK_LOST']

export const TARGET_MODE_LABELS: Record<TargetMode, string> = {
  NORMAL: 'Normal',
  UNAVAILABLE: 'Indisponível',
  ACK_LOST: 'Confirmação perdida',
}

export const TARGET_MODE_HINTS: Record<TargetMode, string> = {
  NORMAL: 'O destino recebe e confirma cada evento.',
  UNAVAILABLE: 'Toda entrega falha: os eventos são retentados com espera crescente e, após 5 tentativas, ficam como "Falhou".',
  ACK_LOST: 'A primeira entrega de cada evento é aplicada, mas a confirmação se perde: o reenvio chega como duplicata e é ignorado.',
}

/** Status a dispatcher may still change by itself (pages refresh while an event is in one of them). */
export const ACTIVE_STATUSES: OutboxEventStatus[] = ['PENDING', 'PROCESSING']
