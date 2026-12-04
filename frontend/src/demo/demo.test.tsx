import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

import { apiRequest, type PageResponse } from '@/api/client'
import { ApiError } from '@/api/errors'
import type { ExamListItem } from '@/api/exams'
import type { EmployeeListItem } from '@/api/employees'
import { AppShell } from '@/components/layout/AppShell'
import { ThemeProvider } from '@/components/theme/ThemeProvider'
import { Toaster } from '@/components/ui/sonner'
import { TooltipProvider } from '@/components/ui/tooltip'
import { HomePage } from '@/features/home/HomePage'
import { jsonResponse, renderPage } from '@/test/render'
import { DEMO_READ_ONLY_MESSAGE, demoRequest } from './demo-api'
import { DemoModeProvider } from './DemoModeProvider'
import { DEMO_STORAGE_KEY, setDemoActive } from './demo-mode'

const stubMatchMedia = () => vi.stubGlobal('matchMedia', (query: string) => ({
  matches: false, media: query, addEventListener: () => {}, removeEventListener: () => {},
  addListener: () => {}, removeListener: () => {}, onchange: null, dispatchEvent: () => false,
}))

describe('demo API', () => {
  it('filters and pages exams like the real API', async () => {
    const completed = await demoRequest<PageResponse<ExamListItem>>('GET', '/exams?status=COMPLETED&page=0&size=2')

    expect(completed.items).toHaveLength(2)
    expect(completed.totalItems).toBeGreaterThan(2)
    expect(completed.items.every((exam) => exam.status === 'COMPLETED')).toBe(true)
    expect(completed.items[0].scheduledDate >= completed.items[1].scheduledDate).toBe(true)
  })

  it('masks CPFs in lists, as the backend does', async () => {
    const page = await demoRequest<PageResponse<EmployeeListItem>>('GET', '/employees?q=mariana')

    expect(page.items).toHaveLength(1)
    expect(page.items[0].maskedCpf).toBe('***.913.576-**')
    expect(page.items[0]).not.toHaveProperty('cpf')
  })

  it('keeps the outbox summary consistent with the event list', async () => {
    const summary = await demoRequest<Record<string, number>>('GET', '/outbox/summary')
    const failed = await demoRequest<PageResponse<{ status: string }>>('GET', '/outbox?status=FAILED')

    expect(summary.FAILED).toBe(failed.totalItems)
    expect(summary.TOTAL).toBe(summary.PENDING + summary.PROCESSING + summary.PROCESSED + summary.FAILED)
  })

  it('refuses every write with a clear read-only message, and reports unknown records', async () => {
    await expect(demoRequest('POST', '/companies')).rejects.toMatchObject({ code: 'DEMO_READ_ONLY', message: DEMO_READ_ONLY_MESSAGE })
    await expect(demoRequest('GET', '/asos/999')).rejects.toBeInstanceOf(ApiError)
  })
})

describe('apiRequest in demo mode', () => {
  afterEach(() => {
    setDemoActive(false)
    vi.unstubAllGlobals()
  })

  it('answers from demo data without calling the backend', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    vi.stubGlobal('fetch', fetchMock)
    setDemoActive(true)

    const companies = await apiRequest<PageResponse<unknown>>('/companies?size=1')

    expect(companies.totalItems).toBe(3)
    expect(fetchMock).not.toHaveBeenCalled()
  })
})

describe('entering and leaving the demo', () => {
  beforeEach(() => {
    stubMatchMedia()
    window.localStorage.clear()
  })
  afterEach(() => {
    setDemoActive(false)
    vi.unstubAllGlobals()
  })

  it('shows an always-visible notice while active and leaves it in one click', async () => {
    render(
      <ThemeProvider>
        <QueryClientProvider client={new QueryClient()}>
          <MemoryRouter>
            <TooltipProvider>
              <DemoModeProvider>
                <AppShell><p>conteúdo</p></AppShell>
              </DemoModeProvider>
              <Toaster />
            </TooltipProvider>
          </MemoryRouter>
        </QueryClientProvider>
      </ThemeProvider>,
    )
    expect(screen.queryByRole('status', { name: 'Modo demonstração ativo' })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Ver demonstração' }))

    expect(screen.getByRole('status', { name: 'Modo demonstração ativo' })).toHaveTextContent('somente leitura')
    expect(window.localStorage.getItem(DEMO_STORAGE_KEY)).toBe('on')
    expect(screen.getAllByRole('button', { name: 'Sair da demonstração' })).toHaveLength(2)

    await userEvent.click(screen.getAllByRole('button', { name: 'Sair da demonstração' })[0])

    expect(screen.queryByRole('status', { name: 'Modo demonstração ativo' })).not.toBeInTheDocument()
    expect(window.localStorage.getItem(DEMO_STORAGE_KEY)).toBeNull()
  })
})

describe('empty system', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('invites to register the first company or open the demo', async () => {
    vi.stubGlobal('fetch', vi.fn<typeof fetch>(async (input) => String(input).includes('/outbox/summary')
      ? jsonResponse(200, { PENDING: 0, PROCESSING: 0, PROCESSED: 0, FAILED: 0, TOTAL: 0 })
      : jsonResponse(200, { items: [], page: 0, size: 1, totalItems: 0, totalPages: 0 })))
    renderPage(<HomePage />)

    expect(await screen.findByText('Comece por aqui')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Cadastrar empresa/ })).toHaveAttribute('href', '/empresas/nova')
    expect(screen.getByRole('button', { name: /Ver demonstração/ })).toBeInTheDocument()
  })
})
