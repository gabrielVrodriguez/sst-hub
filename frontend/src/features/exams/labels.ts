/** pt-BR labels for the exam codes returned by the API (the console owns user-facing text). */

export type ExamType = 'ADMISSION' | 'PERIODIC' | 'RETURN_TO_WORK' | 'RISK_CHANGE' | 'DISMISSAL'
export type ExamStatus = 'SCHEDULED' | 'RESULT_PENDING' | 'COMPLETED' | 'CANCELLED'
export type ProfessionalConclusion = 'FIT' | 'UNFIT'
export type ClinicRequestOutcome = 'COMPLETED' | 'PENDING' | 'NOT_FOUND' | 'UNAVAILABLE' | 'INVALID_RESPONSE'

export const EXAM_TYPES: ExamType[] = ['ADMISSION', 'PERIODIC', 'RETURN_TO_WORK', 'RISK_CHANGE', 'DISMISSAL']
export const CONCLUSIONS: ProfessionalConclusion[] = ['FIT', 'UNFIT']
export const EXAM_STATUSES: ExamStatus[] = ['SCHEDULED', 'RESULT_PENDING', 'COMPLETED', 'CANCELLED']

export const EXAM_TYPE_LABELS: Record<ExamType, string> = {
  ADMISSION: 'Admissional',
  PERIODIC: 'Periódico',
  RETURN_TO_WORK: 'Retorno ao trabalho',
  RISK_CHANGE: 'Mudança de risco ocupacional',
  DISMISSAL: 'Demissional',
}

export const EXAM_STATUS_LABELS: Record<ExamStatus, string> = {
  SCHEDULED: 'Agendado',
  RESULT_PENDING: 'Aguardando resultado',
  COMPLETED: 'Concluído',
  CANCELLED: 'Cancelado',
}

export const CONCLUSION_LABELS: Record<ProfessionalConclusion, string> = {
  FIT: 'Apto',
  UNFIT: 'Inapto',
}

export const CLINIC_OUTCOME_LABELS: Record<ClinicRequestOutcome, string> = {
  COMPLETED: 'Resultado recebido',
  PENDING: 'Resultado pendente',
  NOT_FOUND: 'Protocolo não encontrado',
  UNAVAILABLE: 'Clínica indisponível',
  INVALID_RESPONSE: 'Resposta inválida',
}

/** Page titles: "Exame periódico", but "Exame de retorno ao trabalho". */
export const EXAM_TITLES: Record<ExamType, string> = {
  ADMISSION: 'Exame admissional',
  PERIODIC: 'Exame periódico',
  RETURN_TO_WORK: 'Exame de retorno ao trabalho',
  RISK_CHANGE: 'Exame de mudança de risco ocupacional',
  DISMISSAL: 'Exame demissional',
}
