import { screen } from '@testing-library/react'

import { jsonResponse, renderPage } from '@/test/render'
import { HomePage } from './HomePage'

const page = (totalItems: number) => ({ items: [], page: 0, size: 1, totalItems, totalPages: totalItems })

/** Answers each list request with a total derived from its URL. */
function api() {
  return vi.fn<typeof fetch>(async (input) => {
    const url = new URL(String(input), 'http://localhost')
    const path = url.pathname.replace('/sst-hub-backend/api', '')
    const status = url.searchParams.get('status')
    const conclusion = url.searchParams.get('conclusion')
    if (path === '/outbox/summary') return jsonResponse(200, { PENDING: 1, PROCESSING: 0, PROCESSED: 3, FAILED: 2, TOTAL: 6 })
    if (path === '/companies') return jsonResponse(200, page(3))
    if (path === '/employees') return jsonResponse(200, page(8))
    if (path === '/asos') return jsonResponse(200, page(conclusion === 'FIT' ? 2 : conclusion === 'UNFIT' ? 1 : 3))
    if (path === '/exams') {
      const totals: Record<string, number> = { SCHEDULED: 2, RESULT_PENDING: 1, COMPLETED: 4, CANCELLED: 1 }
      return jsonResponse(200, page(totals[status ?? ''] ?? 0))
    }
    throw new Error('unexpected request ' + url.pathname + url.search)
  })
}

describe('HomePage', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('shows the counts, each linking to its filtered list', async () => {
    vi.stubGlobal('fetch', api())
    renderPage(<HomePage />)

    expect(await screen.findByRole('link', { name: 'Empresas: 3' })).toHaveAttribute('href', '/empresas')
    expect(screen.getByRole('link', { name: 'Funcionários: 8' })).toHaveAttribute('href', '/funcionarios')
    expect(screen.getByRole('link', { name: 'Exames Aguardando resultado: 1' })).toHaveAttribute('href', '/exames?status=RESULT_PENDING')
    expect(screen.getByRole('link', { name: 'Exames Concluído: 4' })).toHaveAttribute('href', '/exames?status=COMPLETED')
    expect(screen.getByRole('link', { name: 'ASOs: 3' })).toHaveAttribute('href', '/asos')
    expect(screen.getByRole('link', { name: 'ASOs Inapto: 1' })).toHaveAttribute('href', '/asos?conclusao=UNFIT')
    expect(screen.getByRole('link', { name: 'Eventos Falhou: 2' })).toHaveAttribute('href', '/integracao?status=FAILED')
    expect(screen.getByText('Aguardando resultado')).toBeInTheDocument()
  })

  it('reports a loading failure with a retry', async () => {
    vi.stubGlobal('fetch', vi.fn<typeof fetch>(async () => jsonResponse(503, { code: 'HTTP_503', message: 'Serviço indisponível.', fieldErrors: [] })))
    renderPage(<HomePage />)

    expect(await screen.findByText('Não foi possível carregar a visão geral')).toBeInTheDocument()
  })
})
