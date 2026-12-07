import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { EventStatusBadge } from '@/components/status/EventStatusBadge'
import { ExamDetailPage } from '@/features/exams/ExamDetailPage'
import { OUTBOX_STATUSES, OUTBOX_STATUS_LABELS } from '@/features/outbox/labels'
import { jsonResponse, renderPage } from '@/test/render'
import { AsoDetailPage } from './AsoDetailPage'
import { AsosPage } from './AsosPage'

const aso = (overrides: Record<string, unknown> = {}) => ({
  id: 7, examId: 5, employeeId: 10, employeeName: 'Ana Souza', companyId: 1, companyLegalName: 'Alfa Ltda',
  examType: 'PERIODIC', examDate: '2026-12-02', conclusion: 'FIT', issuedAt: '2026-12-03T15:00:00Z',
  jobTitle: 'Soldadora', department: 'Produção', companyCnpj: 'SS.T00.000/0001-40', resultAt: '2026-12-03T12:00:00Z',
  professionalId: 'PRF-SIM-0001', clinicReference: 'SIM-0001-FIT',
  event: { eventId: '3f1c2b6e-0000-4000-8000-000000000001', eventType: 'ASO_ISSUED', status: 'PENDING', attempts: 0, createdAt: '2026-12-03T15:00:00Z' },
  ...overrides,
})

const completedExam = (overrides: Record<string, unknown> = {}) => ({
  id: 5, version: 4, employeeId: 10, employeeName: 'Ana Souza', companyId: 1, companyLegalName: 'Alfa Ltda',
  examType: 'PERIODIC', scheduledDate: '2026-12-02', status: 'COMPLETED', clinicReference: 'SIM-0001-FIT',
  result: { conclusion: 'FIT', resultAt: '2026-12-03T12:00:00Z', professionalId: 'PRF-SIM-0001', externalReference: 'SIM-0001-FIT' },
  history: [], clinicRequests: [],
  ...overrides,
})

describe('EventStatusBadge', () => {
  it.each(OUTBOX_STATUSES)('shows the pt-BR label for %s', (status) => {
    render(<EventStatusBadge status={status} />)
    expect(screen.getByText(OUTBOX_STATUS_LABELS[status])).toBeInTheDocument()
  })
})

describe('ASO pages', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  it('shows the ASO as a document with its sections, conclusion and pending integration event', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, aso()))
    renderPage(<AsoDetailPage />, { path: '/asos/:id', route: '/asos/7' })

    expect(await screen.findByText('SS.T00.000/0001-40')).toBeInTheDocument()
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Ana Souza')
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('ASO nº 7')
    for (const section of ['Empregador', 'Trabalhador', 'Exame', 'Conclusão']) {
      expect(screen.getByRole('region', { name: section })).toBeInTheDocument()
    }
    expect(within(screen.getByRole('region', { name: 'Conclusão' })).getByText('Apto')).toBeInTheDocument()
    expect(screen.getByText('PRF-SIM-0001')).toBeInTheDocument()
    expect(screen.getByText('Pendente')).toBeInTheDocument()
    expect(screen.getByText('ASO emitido')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ver exame/ })).toHaveAttribute('href', '/exames/5')
  })

  it('shows the last error of a failed event', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, aso({ event: { ...aso().event, status: 'FAILED', attempts: 5, lastError: 'Destino indisponível.' } })))
    renderPage(<AsoDetailPage />, { path: '/asos/:id', route: '/asos/7' })

    expect(await screen.findByText('Falhou')).toBeInTheDocument()
    expect(screen.getByText('Destino indisponível.')).toBeInTheDocument()
  })

  it('lists ASOs and filters by conclusion through the URL', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { items: [aso({ conclusion: 'UNFIT' })], page: 0, size: 20, totalItems: 1, totalPages: 1 }))
    renderPage(<AsosPage />, { path: '/asos', route: '/asos?conclusao=UNFIT' })

    const links = await screen.findAllByRole('link', { name: /nº 7/ })
    expect(links[0]).toHaveAttribute('href', '/asos/7')
    expect(screen.getAllByText('Ana Souza').length).toBeGreaterThan(0)
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/asos?conclusion=UNFIT&page=0&size=20', expect.anything())
  })

  it('explains how to get an ASO when none was issued', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { items: [], page: 0, size: 20, totalItems: 0, totalPages: 0 }))
    renderPage(<AsosPage />, { path: '/asos', route: '/asos' })

    expect(await screen.findByText('Nenhum ASO emitido')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver exames concluídos' })).toHaveAttribute('href', '/exames?status=COMPLETED')
  })
})

describe('ASO issuance from the exam detail', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  const open = () => renderPage(<ExamDetailPage />, { path: '/exames/:id', route: '/exames/5' })

  it('issues the ASO after confirmation and leaves the exam page', async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, completedExam()))
      .mockResolvedValueOnce(jsonResponse(201, aso()))
      .mockResolvedValue(jsonResponse(200, completedExam({ asoId: 7 })))
    open()

    await userEvent.click(await screen.findByRole('button', { name: /Emitir ASO/ }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Emitir ASO' }))

    expect(await screen.findByText('outra página')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/exams/5/aso', expect.objectContaining({ method: 'POST' }))
    expect(await screen.findByText('ASO emitido.')).toBeInTheDocument()
  })

  it('links to the ASO once it exists', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, completedExam({ asoId: 7 })))
    open()

    expect(await screen.findByRole('link', { name: /Ver ASO/ })).toHaveAttribute('href', '/asos/7')
    expect(screen.queryByRole('button', { name: /Emitir ASO/ })).not.toBeInTheDocument()
  })

  it('on a conflict, shows the message and reloads the exam (which then links the ASO)', async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, completedExam()))
      .mockResolvedValueOnce(jsonResponse(409, { code: 'CONFLICT', message: 'Este exame já tem um ASO emitido.', fieldErrors: [{ field: 'examId', message: 'Este exame já tem um ASO emitido.' }] }))
      .mockResolvedValue(jsonResponse(200, completedExam({ asoId: 7 })))
    open()

    await userEvent.click(await screen.findByRole('button', { name: /Emitir ASO/ }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Emitir ASO' }))

    expect((await within(dialog).findAllByText('Este exame já tem um ASO emitido.')).length).toBeGreaterThan(0)
    expect(fetchMock).toHaveBeenLastCalledWith('/sst-hub-backend/api/exams/5', expect.anything())
    await userEvent.keyboard('{Escape}')
    expect(await screen.findByRole('link', { name: /Ver ASO/ })).toHaveAttribute('href', '/asos/7')
  })

  it('does not offer the ASO for exams that are not completed', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, completedExam({ status: 'RESULT_PENDING', result: undefined })))
    open()

    expect(await screen.findByRole('button', { name: /Cancelar/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Emitir ASO/ })).not.toBeInTheDocument()
  })
})

describe('ASO live event status', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('refreshes while the event is pending and stops once it is processed', async () => {
    const fetchMock = vi.fn<typeof fetch>()
      .mockResolvedValueOnce(jsonResponse(200, aso()))
      .mockResolvedValue(jsonResponse(200, aso({ event: { ...aso().event, status: 'PROCESSED', attempts: 1, processedAt: '2026-12-03T15:00:02Z' } })))
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<AsoDetailPage />, { path: '/asos/:id', route: '/asos/7' })

    expect(await screen.findByText('Pendente')).toBeInTheDocument()
    expect(await screen.findByText('Processado', {}, { timeout: 4000 })).toBeInTheDocument()
    expect(screen.getByText('Processado em')).toBeInTheDocument()
    const calls = fetchMock.mock.calls.length
    await new Promise((resolve) => setTimeout(resolve, 2500))
    expect(fetchMock.mock.calls.length).toBe(calls)
  }, 10000)
})
