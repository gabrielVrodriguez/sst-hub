import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { jsonResponse, renderPage } from '@/test/render'
import { ExamDetailPage } from './ExamDetailPage'
import { ScheduleExamPage } from './ScheduleExamPage'

const exam = (overrides: Record<string, unknown> = {}) => ({
  id: 5, version: 2, employeeId: 10, employeeName: 'Ana Souza', companyId: 1, companyLegalName: 'Alfa Ltda',
  examType: 'PERIODIC', scheduledDate: '2026-12-10', status: 'SCHEDULED',
  history: [{ toStatus: 'SCHEDULED', changedAt: '2026-12-03T13:00:00Z', note: 'Agendado para 10/12/2026.' }],
  clinicRequests: [],
  ...overrides,
})

const awaiting = (overrides: Record<string, unknown> = {}) => exam({ status: 'RESULT_PENDING', version: 3, clinicReference: 'SIM-0001-FIT', ...overrides })

const completed = exam({
  status: 'COMPLETED', version: 4, clinicReference: 'SIM-0001-FIT',
  result: { conclusion: 'FIT', resultAt: '2026-12-03T14:00:00Z', professionalId: 'PRF-SIM-0001', externalReference: 'SIM-0001-FIT' },
  clinicRequests: [{ requestedAt: '2026-12-03T14:05:00Z', outcome: 'COMPLETED', durationMs: 41, summary: 'Resultado recebido e registrado: Apto.' }],
})

describe('ExamDetailPage', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  const open = () => renderPage(<ExamDetailPage />, { path: '/exames/:id', route: '/exames/5' })

  it('offers performed, reschedule and cancel for a scheduled exam and shows the history', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, exam()))
    open()

    expect(await screen.findByRole('button', { name: /Registrar realização/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Reagendar/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Cancelar/ })).toBeInTheDocument()
    expect(screen.getByText('Agendado para 10/12/2026.')).toBeInTheDocument()
  })

  it('while awaiting the result, offers cancellation, the reference editor and the result request', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, awaiting()))
    open()

    expect(await screen.findByRole('button', { name: /Cancelar/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Registrar realização/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Reagendar/ })).not.toBeInTheDocument()
    expect(screen.getByLabelText('Protocolo da clínica')).toHaveValue('SIM-0001-FIT')
    expect(screen.getByRole('button', { name: 'Buscar resultado na clínica' })).toBeEnabled()
    expect(screen.getByText('Nenhuma consulta realizada.')).toBeInTheDocument()
  })

  it('disables the result request without a clinic reference and explains why', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, awaiting({ clinicReference: undefined })))
    open()

    const button = await screen.findByRole('button', { name: 'Buscar resultado na clínica' })
    expect(button).toBeDisabled()
    expect(button).toHaveAccessibleDescription('Informe o protocolo da clínica para buscar o resultado.')
  })

  it('requests the result with the loaded version and shows the completed exam', async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, awaiting()))
      .mockResolvedValueOnce(jsonResponse(200, { outcome: 'COMPLETED', exam: completed }))
    open()

    await userEvent.click(await screen.findByRole('button', { name: 'Buscar resultado na clínica' }))

    expect(await screen.findByText('Resultado recebido: Apto. Exame concluído.')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenLastCalledWith('/sst-hub-backend/api/exams/5/request-result',
      expect.objectContaining({ method: 'POST', body: '{"version":3}' }))
    expect(screen.getByText('PRF-SIM-0001')).toBeInTheDocument()
    expect(screen.getByText('Resultado recebido e registrado: Apto.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Buscar resultado na clínica' })).not.toBeInTheDocument()
  })

  it('informs when the clinic has not released the result yet', async () => {
    const pendingRequest = { requestedAt: '2026-12-03T14:05:00Z', outcome: 'PENDING', durationMs: 12, summary: 'Resultado ainda não liberado pela clínica.' }
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, awaiting()))
      .mockResolvedValueOnce(jsonResponse(200, { outcome: 'PENDING', exam: awaiting({ clinicRequests: [pendingRequest] }) }))
    open()

    await userEvent.click(await screen.findByRole('button', { name: 'Buscar resultado na clínica' }))

    expect(await screen.findByText('A clínica ainda não liberou o resultado. Tente novamente mais tarde.')).toBeInTheDocument()
    expect(screen.getByText('Resultado pendente')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Buscar resultado na clínica' })).toBeEnabled()
  })

  it.each([
    [422, 'CLINIC_REFERENCE_NOT_FOUND', 'A clínica não encontrou este protocolo. Confira o protocolo do exame.', 'NOT_FOUND', 'Protocolo não encontrado'],
    [503, 'CLINIC_UNAVAILABLE', 'A clínica não respondeu. Tente novamente em alguns instantes.', 'UNAVAILABLE', 'Clínica indisponível'],
    [502, 'CLINIC_INVALID_RESPONSE', 'A clínica retornou uma resposta inválida. O exame não foi alterado.', 'INVALID_RESPONSE', 'Resposta inválida'],
  ])('on HTTP %i %s, shows the message and reloads the exam with the logged attempt', async (status, code, message, outcome, label) => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, awaiting()))
      .mockResolvedValueOnce(jsonResponse(status, { code, message, fieldErrors: [] }))
      .mockResolvedValueOnce(jsonResponse(200, awaiting({ clinicRequests: [{ requestedAt: '2026-12-03T14:05:00Z', outcome, durationMs: 2009 }] })))
    open()

    await userEvent.click(await screen.findByRole('button', { name: 'Buscar resultado na clínica' }))

    expect(await screen.findByText(message)).toBeInTheDocument()
    expect(await screen.findByText(label)).toBeInTheDocument()
    expect(screen.getByText(/2,0 s/)).toBeInTheDocument()
    expect(fetchMock).toHaveBeenLastCalledWith('/sst-hub-backend/api/exams/5', expect.anything())
  })

  it('shows the recorded result of a completed exam and offers no action', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, completed))
    open()

    expect(await screen.findByText('Apto')).toBeInTheDocument()
    expect(screen.getByText('PRF-SIM-0001')).toBeInTheDocument()
    expect(screen.getByText('Resultado recebido')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Cancelar|Buscar resultado/ })).not.toBeInTheDocument()
    expect(screen.queryByLabelText('Protocolo da clínica')).not.toBeInTheDocument()
  })

  it('offers no action for a cancelled exam and shows the reason', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, exam({ status: 'CANCELLED', cancellationReason: 'Funcionário desligado' })))
    open()

    expect(await screen.findByText('Funcionário desligado')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Cancelar/ })).not.toBeInTheDocument()
  })

  it('requires a reason before cancelling', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, exam()))
    open()

    await userEvent.click(await screen.findByRole('button', { name: /Cancelar/ }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Cancelar exame' }))

    expect(await within(dialog).findByText(/Informe o motivo do cancelamento/)).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('cancels with the loaded version and the reason', async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, exam()))
      .mockResolvedValueOnce(jsonResponse(200, exam({ status: 'CANCELLED', version: 3, cancellationReason: 'Funcionário desligado' })))
    open()

    await userEvent.click(await screen.findByRole('button', { name: /Cancelar/ }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Motivo do cancelamento'), 'Funcionário desligado')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Cancelar exame' }))

    expect(await screen.findByText('Funcionário desligado')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenLastCalledWith('/sst-hub-backend/api/exams/5/cancel',
      expect.objectContaining({ method: 'POST', body: '{"version":2,"reason":"Funcionário desligado"}' }))
  })

  it('on a concurrent modification, shows the message and reloads the exam', async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, exam()))
      .mockResolvedValueOnce(jsonResponse(409, { code: 'CONCURRENT_MODIFICATION', message: 'O exame foi alterado por outra operação.', fieldErrors: [] }))
      .mockResolvedValueOnce(jsonResponse(200, exam({ status: 'RESULT_PENDING', version: 3 })))
    open()

    await userEvent.click(await screen.findByRole('button', { name: /Registrar realização/ }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Registrar realização' }))

    expect(await within(dialog).findByText('O exame foi alterado por outra operação.')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledTimes(3)
    expect(fetchMock).toHaveBeenLastCalledWith('/sst-hub-backend/api/exams/5', expect.anything())
  })
})

describe('ScheduleExamPage', () => {
  beforeEach(() => vi.stubGlobal('fetch', vi.fn<typeof fetch>()))
  afterEach(() => vi.unstubAllGlobals())

  it('reports the missing company, employee, type and date', async () => {
    renderPage(<ScheduleExamPage />)

    await userEvent.click(screen.getByRole('button', { name: 'Agendar exame' }))

    expect(await screen.findByText('Empresa é obrigatória.')).toBeInTheDocument()
    expect(screen.getByText('Funcionário é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('Tipo de exame é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('Data do exame é obrigatória.')).toBeInTheDocument()
  })
})

describe('ScheduleExamPage: company first', () => {
  const company = { id: 1, legalName: 'Alfa Ltda', cnpj: '11.222.333/0001-81' }
  const employee = { id: 10, companyId: 1, companyLegalName: 'Alfa Ltda', fullName: 'Ana Souza', cpf: '529.982.247-25',
    birthDate: '1990-05-10', admissionDate: '2020-01-06', jobTitle: 'Soldadora', department: 'Produção' }
  const listItem = { id: 10, fullName: 'Ana Souza', maskedCpf: '***.982.247-**', companyId: 1, companyLegalName: 'Alfa Ltda',
    jobTitle: 'Soldadora', department: 'Produção', admissionDate: '2020-01-06' }
  const page = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1 })

  const fetchMock = vi.fn<typeof fetch>(async (input) => {
    const url = String(input)
    if (url.includes('/companies/1')) return jsonResponse(200, company)
    if (url.includes('/companies')) return jsonResponse(200, page([company]))
    if (url.includes('/employees/10')) return jsonResponse(200, employee)
    if (url.includes('/employees')) return jsonResponse(200, page([listItem]))
    throw new Error('unexpected ' + url)
  })
  beforeEach(() => {
    fetchMock.mockClear()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  it('enables the employee only after the company and searches within it', async () => {
    renderPage(<ScheduleExamPage />)
    expect(screen.getByRole('combobox', { name: /Funcionário/ })).toBeDisabled()
    expect(screen.getByText('Selecione a empresa primeiro.')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('combobox', { name: /Empresa/ }))
    await userEvent.click(await screen.findByRole('option', { name: /Alfa Ltda/ }))
    await userEvent.click(screen.getByRole('combobox', { name: /Funcionário/ }))

    expect(await screen.findByRole('option', { name: /Ana Souza/ })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith(expect.stringContaining('/employees?companyId=1'), expect.anything())
  })

  it("fills the company from the employee when opened from the employee's page", async () => {
    renderPage(<ScheduleExamPage />, { path: '/exames/novo', route: '/exames/novo?funcionario=10' })

    await waitFor(() => expect(screen.getByRole('combobox', { name: /Empresa/ })).toHaveTextContent('Alfa Ltda'))
    expect(screen.getByRole('combobox', { name: /Funcionário/ })).toBeEnabled()
    expect(await screen.findByText('Ana Souza')).toBeInTheDocument()
  })
})
