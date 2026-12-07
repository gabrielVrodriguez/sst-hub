import type { Aso, AsoEvent } from '@/api/asos'
import type { Company } from '@/api/companies'
import type { Employee } from '@/api/employees'
import type { ClinicRequest, Exam, ExamHistoryEntry, ExamResult } from '@/api/exams'
import type { OutboxEvent, TargetStatus } from '@/api/outbox'
import type { ExamStatus, ExamType, ProfessionalConclusion } from '@/features/exams/labels'

/**
 * Synthetic demo data, built relative to "now" so it always looks current. Fictitious names,
 * documents and references only (the documents are valid synthetic numbers, as in the seed).
 */
export interface DemoData {
  companies: Company[]
  employees: Employee[]
  exams: Exam[]
  asos: Aso[]
  events: OutboxEvent[]
  target: TargetStatus
}

const DAY = 86_400_000

export function buildDemoData(now = new Date()): DemoData {
  const at = (days: number, hours = 0, minutes = 0) =>
    new Date(Math.floor(now.getTime() / 60_000) * 60_000 + days * DAY + hours * 3_600_000 + minutes * 60_000).toISOString()
  const dateOf = (days: number) => at(days).slice(0, 10)

  const companies: Company[] = [
    { id: 1, legalName: 'Metalúrgica Horizonte Ltda', tradeName: 'Horizonte Metais', cnpj: '48.291.736/0001-92' },
    { id: 2, legalName: 'Construtora Vale Verde S.A.', tradeName: 'Vale Verde', cnpj: 'SD.HB2.7K5/0001-27' },
    { id: 3, legalName: 'Logística Aurora Ltda', tradeName: 'Aurora Log', cnpj: '73.051.894/0001-12' },
  ]
  const company = (id: number) => companies.find((item) => item.id === id) as Company

  const people: Array<[number, number, string, string, string, string, string, string, string?]> = [
    [1, 1, 'Mariana Costa Ribeiro', '284.913.576-37', '1988-04-12', '2019-03-04', 'Soldadora', 'Produção', 'HZ-0142'],
    [2, 1, 'Rafael Almeida Souza', '615.207.398-77', '1992-09-30', '2021-07-12', 'Operador de empilhadeira', 'Logística interna'],
    [3, 1, 'Beatriz Nogueira Lima', '903.726.154-06', '1985-01-22', '2016-02-01', 'Técnica de segurança do trabalho', 'SESMT', 'HZ-0031'],
    [4, 2, 'Carlos Eduardo Pires', '147.852.963-64', '1979-06-05', '2012-08-20', 'Mestre de obras', 'Obras'],
    [5, 2, 'Juliana Martins Rocha', '358.046.719-01', '1995-11-17', '2023-01-09', 'Engenheira civil', 'Projetos'],
    [6, 2, 'Thiago Ferreira Santos', '726.391.845-55', '1990-03-28', '2018-05-14', 'Eletricista', 'Manutenção'],
    [7, 3, 'Fernanda Oliveira Gomes', '519.630.287-59', '1993-08-09', '2020-10-05', 'Motorista', 'Frota'],
    [8, 3, 'Lucas Barbosa Teixeira', '840.275.136-90', '1998-12-03', '2024-02-19', 'Auxiliar de armazém', 'Armazém'],
  ]
  const employees: Employee[] = people.map(([id, companyId, fullName, cpf, birthDate, admissionDate, jobTitle, department, registrationNumber]) => ({
    id, companyId, companyLegalName: company(companyId).legalName, fullName, cpf, birthDate, admissionDate, jobTitle, department, registrationNumber,
  }))
  const employee = (id: number) => employees.find((item) => item.id === id) as Employee

  interface ExamPlan {
    id: number
    employeeId: number
    type: ExamType
    day: number
    status: ExamStatus
    reference?: string
    conclusion?: ProfessionalConclusion
    asoId?: number
    requests?: ClinicRequest[]
    cancellationReason?: string
  }
  const plans: ExamPlan[] = [
    { id: 1, employeeId: 1, type: 'ADMISSION', day: -20, status: 'COMPLETED', reference: 'SIM-DEMO01-FIT', conclusion: 'FIT', asoId: 1 },
    { id: 2, employeeId: 2, type: 'PERIODIC', day: -15, status: 'COMPLETED', reference: 'SIM-DEMO02-UNFIT', conclusion: 'UNFIT', asoId: 2 },
    { id: 3, employeeId: 4, type: 'PERIODIC', day: -10, status: 'COMPLETED', reference: 'SIM-DEMO03-FIT', conclusion: 'FIT', asoId: 3 },
    { id: 4, employeeId: 3, type: 'ADMISSION', day: -400, status: 'COMPLETED', reference: 'CLN-1001', conclusion: 'FIT', asoId: 4 },
    { id: 5, employeeId: 6, type: 'PERIODIC', day: -5, status: 'COMPLETED', reference: 'SIM-DEMO05-FIT', conclusion: 'FIT', asoId: 5 },
    { id: 6, employeeId: 8, type: 'RISK_CHANGE', day: -1, status: 'COMPLETED', reference: 'SIM-DEMO06-FIT', conclusion: 'FIT' },
    {
      id: 7, employeeId: 5, type: 'RETURN_TO_WORK', day: -2, status: 'RESULT_PENDING', reference: 'SIM-DEMO07-PENDING',
      requests: [
        { requestedAt: at(0, -1), outcome: 'PENDING', durationMs: 38, summary: 'Resultado ainda não liberado pela clínica.' },
        { requestedAt: at(-1, -3), outcome: 'UNAVAILABLE', durationMs: 2004, summary: 'Clínica indisponível (SocketTimeoutException).' },
      ],
    },
    { id: 8, employeeId: 4, type: 'RETURN_TO_WORK', day: 0, status: 'RESULT_PENDING' },
    { id: 9, employeeId: 3, type: 'PERIODIC', day: 5, status: 'SCHEDULED', reference: 'SIM-DEMO09-FIT' },
    { id: 10, employeeId: 6, type: 'DISMISSAL', day: 7, status: 'SCHEDULED' },
    { id: 11, employeeId: 1, type: 'PERIODIC', day: 12, status: 'SCHEDULED' },
    { id: 12, employeeId: 7, type: 'PERIODIC', day: 3, status: 'CANCELLED', cancellationReason: 'Funcionário transferido para outra unidade.' },
  ]

  const results: Record<number, ExamResult> = {}
  const exams: Exam[] = plans.map((plan) => {
    const person = employee(plan.employeeId)
    const history: ExamHistoryEntry[] = [{ toStatus: 'SCHEDULED', changedAt: at(plan.day - 7), note: `Agendado para ${dateOf(plan.day).split('-').reverse().join('/')}.` }]
    if (plan.status === 'RESULT_PENDING' || plan.status === 'COMPLETED') {
      history.push({ fromStatus: 'SCHEDULED', toStatus: 'RESULT_PENDING', changedAt: at(plan.day, 9), note: 'Exame realizado; aguardando resultado da clínica.' })
    }
    let result: ExamResult | undefined
    let requests = plan.requests ?? []
    if (plan.status === 'COMPLETED' && plan.conclusion && plan.reference) {
      result = { conclusion: plan.conclusion, resultAt: at(plan.day, 15), professionalId: `PRF-SIM-DEMO${String(plan.id).padStart(2, '0')}`, externalReference: plan.reference }
      results[plan.id] = result
      const label = plan.conclusion === 'FIT' ? 'Apto' : 'Inapto'
      history.push({ fromStatus: 'RESULT_PENDING', toStatus: 'COMPLETED', changedAt: at(plan.day, 16), note: `Resultado recebido da clínica: ${label}.` })
      requests = [{ requestedAt: at(plan.day, 16), outcome: 'COMPLETED', durationMs: 41 + plan.id, summary: `Resultado recebido e registrado: ${label}.` }, ...requests]
    }
    if (plan.status === 'CANCELLED') {
      history.push({ fromStatus: 'SCHEDULED', toStatus: 'CANCELLED', changedAt: at(-1, 10), note: `Cancelado: ${plan.cancellationReason}` })
    }
    return {
      id: plan.id, version: history.length - 1, employeeId: person.id, employeeName: person.fullName,
      companyId: person.companyId, companyLegalName: person.companyLegalName, examType: plan.type,
      scheduledDate: dateOf(plan.day), status: plan.status, clinicReference: plan.reference,
      cancellationReason: plan.cancellationReason, result, history, clinicRequests: requests, asoId: plan.asoId,
    }
  })

  const eventPlans: Record<number, Omit<AsoEvent, 'eventId' | 'eventType' | 'createdAt'>> = {
    1: { status: 'PROCESSED', attempts: 1, processedAt: at(-20, 16, 1) },
    2: { status: 'PROCESSED', attempts: 2, lastError: 'Confirmação do destino perdida (simulado).', processedAt: at(-15, 16, 1) },
    3: { status: 'FAILED', attempts: 5, lastError: 'Destino indisponível (simulado).' },
    4: { status: 'PROCESSED', attempts: 1, processedAt: at(-400, 16, 1) },
    5: { status: 'PENDING', attempts: 2, lastError: 'Destino indisponível (simulado).', nextAttemptAt: at(0, 0, 1) },
  }
  const asos: Aso[] = exams.filter((exam) => exam.asoId).map((exam) => {
    const person = employee(exam.employeeId)
    const result = results[exam.id]
    const asoId = exam.asoId as number
    const issuedAt = at((plans.find((plan) => plan.id === exam.id) as ExamPlan).day, 16, 30)
    return {
      id: asoId, examId: exam.id, employeeId: person.id, employeeName: person.fullName, companyId: person.companyId,
      companyLegalName: person.companyLegalName, examType: exam.examType, examDate: exam.scheduledDate, conclusion: result.conclusion,
      issuedAt, jobTitle: person.jobTitle, department: person.department, companyCnpj: company(person.companyId).cnpj,
      resultAt: result.resultAt, professionalId: result.professionalId, clinicReference: result.externalReference,
      event: { eventId: `0d3e5c1a-7b2f-4c6e-9a10-00000000000${asoId}`, eventType: 'ASO_ISSUED', createdAt: issuedAt, ...eventPlans[asoId] },
    }
  })

  const events: OutboxEvent[] = asos.map((aso) => ({
    ...(aso.event as AsoEvent), aggregateType: 'ASO', aggregateId: aso.id, nextAttemptAt: aso.event?.nextAttemptAt ?? aso.issuedAt,
  }))

  return { companies, employees, exams, asos, events, target: { mode: 'NORMAL', received: 4, duplicatesIgnored: 1 } }
}
