import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { jsonResponse, renderPage } from '@/test/render'
import { IntegrationPage } from './IntegrationPage'

const event = (overrides: Record<string, unknown> = {}) => ({
  eventId: '3f1c2b6e-0000-4000-8000-000000000001', eventType: 'ASO_ISSUED', aggregateType: 'ASO', aggregateId: 7,
  status: 'PROCESSED', attempts: 1, createdAt: '2026-12-03T15:00:00Z', nextAttemptAt: '2026-12-03T15:00:00Z',
  processedAt: '2026-12-03T15:00:02Z',
  ...overrides,
})

const page = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1 })

/** Routes the page's requests by URL, so polling and refetches always get a consistent answer. */
function api(routes: Record<string, () => Response>) {
  const keys = Object.keys(routes).sort((left, right) => right.length - left.length)
  return vi.fn<typeof fetch>(async (input, init) => {
    const path = String(input).replace('/sst-hub-backend/api', '').split('?')[0]
    const request = `${init?.method ?? 'GET'} ${path}`
    const key = keys.find((candidate) => request === candidate)
    if (!key) throw new Error('unexpected request ' + request)
    return routes[key]()
  })
}

describe('IntegrationPage', () => {
  afterEach(() => vi.unstubAllGlobals())

  const summary = { PENDING: 1, PROCESSING: 0, PROCESSED: 3, FAILED: 1, TOTAL: 5 }
  const target = { mode: 'NORMAL', received: 3, duplicatesIgnored: 1 }

  it('shows counts per status, the target counters and each event situation', async () => {
    vi.stubGlobal('fetch', api({
      'GET /outbox/summary': () => jsonResponse(200, summary),
      'GET /outbox/target': () => jsonResponse(200, target),
      'GET /outbox': () => jsonResponse(200, page([
        event(),
        event({ eventId: 'e-2', aggregateId: 8, status: 'PENDING', attempts: 2, processedAt: undefined, lastError: 'Destino indisponível (simulado).' }),
        event({ eventId: 'e-3', aggregateId: 9, status: 'FAILED', attempts: 5, processedAt: undefined, lastError: 'Destino indisponível (simulado).' }),
      ])),
    }))
    renderPage(<IntegrationPage />, { path: '/integracao', route: '/integracao' })

    expect(await screen.findByLabelText('3 Processado')).toBeInTheDocument()
    expect(screen.getByLabelText('1 Falhou')).toBeInTheDocument()
    expect(await screen.findByText('Duplicatas ignoradas')).toBeInTheDocument()
    expect(screen.getByLabelText('Modo de simulação')).toHaveTextContent('Normal')
    expect((await screen.findAllByText(/Nova tentativa às/)).length).toBeGreaterThan(0)
    expect(screen.getAllByText('Tentativas esgotadas').length).toBeGreaterThan(0)
    expect(screen.getAllByText('Destino indisponível (simulado).').length).toBeGreaterThan(0)
    expect(screen.getAllByRole('link', { name: 'ASO nº 7' })[0]).toHaveAttribute('href', '/asos/7')
    expect(screen.getAllByRole('button', { name: /Reprocessar/ }).length).toBeGreaterThan(0)
  })

  it('retries a failed event after confirmation', async () => {
    const fetchMock = api({
      'GET /outbox/summary': () => jsonResponse(200, summary),
      'GET /outbox/target': () => jsonResponse(200, target),
      'POST /outbox/e-3/retry': () => jsonResponse(200, event({ eventId: 'e-3', status: 'PENDING', attempts: 0 })),
      'GET /outbox': () => jsonResponse(200, page([event({ eventId: 'e-3', status: 'FAILED', attempts: 5, processedAt: undefined, lastError: 'x' })])),
    })
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<IntegrationPage />, { path: '/integracao', route: '/integracao' })

    await userEvent.click((await screen.findAllByRole('button', { name: /Reprocessar/ }))[0])
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Reprocessar' }))

    expect(await screen.findByText('Evento reenfileirado para nova entrega.')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/outbox/e-3/retry', expect.objectContaining({ method: 'POST' }))
  })

  it('changes the simulated target mode and explains it', async () => {
    const fetchMock = api({
      'GET /outbox/summary': () => jsonResponse(200, summary),
      'PUT /outbox/target': () => jsonResponse(200, { ...target, mode: 'UNAVAILABLE' }),
      'GET /outbox/target': () => jsonResponse(200, target),
      'GET /outbox': () => jsonResponse(200, page([])),
    })
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<IntegrationPage />, { path: '/integracao', route: '/integracao' })

    await userEvent.click(await screen.findByLabelText('Modo de simulação'))
    await userEvent.click(await screen.findByRole('option', { name: 'Indisponível' }))

    expect(await screen.findByText('Destino em modo "Indisponível".')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/outbox/target', expect.objectContaining({ method: 'PUT', body: '{"mode":"UNAVAILABLE"}' }))
    expect(screen.getByText(/Toda entrega falha/)).toBeInTheDocument()
    expect(screen.getByText('Nenhum evento registrado')).toBeInTheDocument()
  })

  it('filters by status through the URL', async () => {
    const fetchMock = api({
      'GET /outbox/summary': () => jsonResponse(200, summary),
      'GET /outbox/target': () => jsonResponse(200, target),
      'GET /outbox': () => jsonResponse(200, page([])),
    })
    vi.stubGlobal('fetch', fetchMock)
    renderPage(<IntegrationPage />, { path: '/integracao', route: '/integracao?status=FAILED' })

    expect(await screen.findByText('Nenhum evento com este status')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/outbox?status=FAILED&page=0&size=20', expect.anything())
    expect(screen.getByRole('button', { name: /Falhou/, pressed: true })).toBeInTheDocument()
  })
})
