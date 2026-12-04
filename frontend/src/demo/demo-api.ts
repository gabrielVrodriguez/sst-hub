import type { PageResponse } from '@/api/client'
import { ApiError } from '@/api/errors'
import type { EmployeeListItem } from '@/api/employees'
import type { ExamListItem } from '@/api/exams'
import type { AsoListItem } from '@/api/asos'
import { OUTBOX_STATUSES } from '@/features/outbox/labels'
import { buildDemoData, type DemoData } from './fixtures'

export const DEMO_READ_ONLY_MESSAGE =
  'Ação indisponível no modo demonstração. Saia da demonstração para cadastrar e operar dados reais.'

let data: DemoData | undefined
const demoData = () => (data ??= buildDemoData())

/** Rebuilds the dataset (e.g. on entering demo mode, so dates are relative to now). */
export function resetDemoData() {
  data = undefined
}

function page<T>(items: T[], params: URLSearchParams): PageResponse<T> {
  const size = Math.min(Math.max(Number(params.get('size') ?? 20) || 20, 1), 100)
  const index = Math.max(Number(params.get('page') ?? 0) || 0, 0)
  return {
    items: items.slice(index * size, index * size + size),
    page: index,
    size,
    totalItems: items.length,
    totalPages: Math.ceil(items.length / size),
  }
}

const normalize = (text: string) => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
const digits = (text: string) => text.replace(/[^0-9A-Za-z]/g, '').toUpperCase()
const notFound = (what: string) => new ApiError(404, 'NOT_FOUND', `${what} não encontrado.`)

function find<T extends { id: number }>(items: T[], id: string, what: string): T {
  const item = items.find((candidate) => candidate.id === Number(id))
  if (!item) throw notFound(what)
  return structuredClone(item)
}

/** Answers a console request from the synthetic dataset: reads only, no backend involved. */
function route(method: string, path: string): unknown {
  if (method !== 'GET') throw new ApiError(403, 'DEMO_READ_ONLY', DEMO_READ_ONLY_MESSAGE)
  const url = new URL(path, 'http://demo.local')
  const params = url.searchParams
  const parts = url.pathname.split('/').filter(Boolean)
  const { companies, employees, exams, asos, events, target } = demoData()
  const filterNumber = (key: string) => (params.get(key) ? Number(params.get(key)) : undefined)

  switch (parts[0]) {
    case 'companies': {
      if (parts[1]) return find(companies, parts[1], 'Empresa')
      const q = params.get('q')
      const items = companies
        .filter((company) => !q || normalize(company.legalName).includes(normalize(q)) || normalize(company.tradeName ?? '').includes(normalize(q))
          || digits(company.cnpj).startsWith(digits(q)))
        .sort((left, right) => left.legalName.localeCompare(right.legalName, 'pt-BR'))
      return page(structuredClone(items), params)
    }
    case 'employees': {
      if (parts[1]) return find(employees, parts[1], 'Funcionário')
      const q = params.get('q')
      const companyId = filterNumber('companyId')
      const items: EmployeeListItem[] = employees
        .filter((employee) => (!companyId || employee.companyId === companyId)
          && (!q || normalize(employee.fullName).includes(normalize(q)) || digits(employee.cpf).includes(digits(q))))
        .sort((left, right) => left.fullName.localeCompare(right.fullName, 'pt-BR'))
        .map(({ cpf, birthDate: _birthDate, ...rest }) => ({ ...rest, maskedCpf: `***.${cpf.slice(4, 11)}-**` }))
      return page(items, params)
    }
    case 'exams': {
      if (parts[1]) return find(exams, parts[1], 'Exame')
      const employeeId = filterNumber('employeeId')
      const companyId = filterNumber('companyId')
      const items: ExamListItem[] = exams
        .filter((exam) => (!employeeId || exam.employeeId === employeeId) && (!companyId || exam.companyId === companyId)
          && (!params.get('status') || exam.status === params.get('status')) && (!params.get('type') || exam.examType === params.get('type')))
        .sort((left, right) => right.scheduledDate.localeCompare(left.scheduledDate) || right.id - left.id)
        .map(({ id, employeeId: owner, employeeName, companyId: employer, companyLegalName, examType, scheduledDate, status, clinicReference }) =>
          ({ id, employeeId: owner, employeeName, companyId: employer, companyLegalName, examType, scheduledDate, status, clinicReference }))
      return page(items, params)
    }
    case 'asos': {
      if (parts[1]) return find(asos, parts[1], 'ASO')
      const companyId = filterNumber('companyId')
      const employeeId = filterNumber('employeeId')
      const items: AsoListItem[] = asos
        .filter((aso) => (!companyId || aso.companyId === companyId) && (!employeeId || aso.employeeId === employeeId)
          && (!params.get('conclusion') || aso.conclusion === params.get('conclusion')))
        .sort((left, right) => right.issuedAt.localeCompare(left.issuedAt))
        .map(({ id, examId, employeeId: owner, employeeName, companyId: employer, companyLegalName, examType, examDate, conclusion, issuedAt }) =>
          ({ id, examId, employeeId: owner, employeeName, companyId: employer, companyLegalName, examType, examDate, conclusion, issuedAt }))
      return page(items, params)
    }
    case 'outbox': {
      if (parts[1] === 'summary') {
        const summary: Record<string, number> = { TOTAL: events.length }
        for (const status of OUTBOX_STATUSES) summary[status] = events.filter((event) => event.status === status).length
        return summary
      }
      if (parts[1] === 'target') return structuredClone(target)
      const status = params.get('status')
      return page(structuredClone(events.filter((event) => !status || event.status === status)
        .sort((left, right) => right.createdAt.localeCompare(left.createdAt))), params)
    }
    default:
      throw new ApiError(404, 'NOT_FOUND', 'Recurso não disponível no modo demonstração.')
  }
}

export async function demoRequest<T>(method: string, path: string): Promise<T> {
  return route(method, path) as T
}
