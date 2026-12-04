import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { jsonResponse, renderPage } from '@/test/render'
import { ExamDetailPage } from './ExamDetailPage'
import { ScheduleExamPage } from './ScheduleExamPage'

const exam = (overrides: Record<string, unknown> = {}) => ({
  id: 5, version: 2, employeeId: 10, employeeName: 'Ana Souza', companyId: 1, companyLegalName: 'Alfa Ltda',
  examType: 'PERIODIC', scheduledDate: '2026-12-10', status: 'SCHEDULED',
  history: [{ toStatus: 'SCHEDULED', changedAt: '2026-12-03T13:00:00Z', note: 'Agendado para 10/12/2026.' }],
  ...overrides,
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

  it('offers only cancellation while awaiting the result, and no reference editor', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, exam({ status: 'RESULT_PENDING' })))
    open()

    expect(await screen.findByRole('button', { name: /Cancelar/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Registrar realização/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Reagendar/ })).not.toBeInTheDocument()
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

  it('reports the missing employee, type and date', async () => {
    renderPage(<ScheduleExamPage />)

    await userEvent.click(screen.getByRole('button', { name: 'Agendar exame' }))

    expect(await screen.findByText('Funcionário é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('Tipo de exame é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('Data do exame é obrigatória.')).toBeInTheDocument()
  })
})
