import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

import { HEALTH_URL } from '@/api/health'
import { SystemStatusPage } from './SystemStatusPage'

function jsonResponse(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

function renderPage() {
  return render(
    <MemoryRouter>
      <SystemStatusPage />
    </MemoryRouter>,
  )
}

describe('SystemStatusPage', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('shows a loading state while the health check is running', () => {
    fetchMock.mockReturnValue(new Promise(() => {}))

    renderPage()

    expect(screen.getByRole('status', { name: 'Verificando o status do sistema' })).toBeInTheDocument()
  })

  it('shows the overall status and every dependency as available', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(200, {
        status: 'UP',
        dependencies: { database: { status: 'UP' }, clinicProvider: { status: 'UP' } },
      }),
    )

    renderPage()

    expect(await screen.findByText('Todas as dependências estão respondendo.')).toBeInTheDocument()
    expect(screen.getAllByText('Disponível')).toHaveLength(3)
    expect(screen.getByText('Banco de dados')).toBeInTheDocument()
    expect(screen.getByText('Clínica parceira (SOAP)')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith(HEALTH_URL, expect.anything())
  })

  it('shows an unavailable dependency with its error summary (HTTP 503)', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(503, {
        status: 'DOWN',
        dependencies: {
          database: { status: 'UP' },
          clinicProvider: { status: 'DOWN', detail: 'Clinic provider unavailable (ConnectException)' },
        },
      }),
    )

    renderPage()

    const clinicRow = (await screen.findByText('Clínica parceira (SOAP)')).closest('li')!
    expect(within(clinicRow).getByText('Indisponível')).toBeInTheDocument()
    expect(within(clinicRow).getByText('Clinic provider unavailable (ConnectException)')).toBeInTheDocument()
    expect(screen.getByText(/Uma ou mais dependências estão indisponíveis/)).toBeInTheDocument()
  })

  it('shows an error with a retry action when the backend is unreachable', async () => {
    fetchMock.mockRejectedValueOnce(new TypeError('Failed to fetch')).mockResolvedValueOnce(
      jsonResponse(200, { status: 'UP', dependencies: { database: { status: 'UP' } } }),
    )

    renderPage()

    expect(await screen.findByText('Não foi possível consultar o backend')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }))

    expect(await screen.findByText('Todas as dependências estão respondendo.')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledTimes(2)
  })
})
