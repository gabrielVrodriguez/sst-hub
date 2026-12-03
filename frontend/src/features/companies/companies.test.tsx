import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { jsonResponse, renderPage } from '@/test/render'
import { CompaniesPage } from './CompaniesPage'
import { NewCompanyPage } from './NewCompanyPage'

const page = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: items.length ? 1 : 0 })

describe('CompaniesPage', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  it('lists companies with formatted CNPJ and links to their details', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, page([{ id: 7, legalName: 'Padaria Central', cnpj: '12.ABC.345/01DE-35' }])))

    renderPage(<CompaniesPage />, { path: '/empresas', route: '/empresas' })

    const table = await screen.findByRole('table')
    expect(within(table).getByRole('link', { name: 'Padaria Central' })).toHaveAttribute('href', '/empresas/7')
    expect(within(table).getByText('12.ABC.345/01DE-35')).toBeInTheDocument()
  })

  it('invites to register the first company when the list is empty', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, page([])))

    renderPage(<CompaniesPage />, { path: '/empresas', route: '/empresas' })

    expect(await screen.findByText('Nenhuma empresa cadastrada')).toBeInTheDocument()
  })

  it('shows an error with retry when the API fails', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    renderPage(<CompaniesPage />, { path: '/empresas', route: '/empresas' })

    expect(await screen.findByText('Não foi possível carregar as empresas')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Tentar novamente' })).toBeInTheDocument()
  })

  it('sends the search term from the URL', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, page([])))

    renderPage(<CompaniesPage />, { path: '/empresas', route: '/empresas?q=metal' })

    await screen.findByText('Nenhuma empresa encontrada')
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/companies?q=metal&page=0&size=20', expect.anything())
  })
})

describe('NewCompanyPage', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  it('validates required fields and the CNPJ check digits before calling the API', async () => {
    renderPage(<NewCompanyPage />)

    await userEvent.type(screen.getByLabelText(/CNPJ/), '11222333000180')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar empresa' }))

    expect(await screen.findByText('Razão social é obrigatória.')).toBeInTheDocument()
    expect(screen.getByText('CNPJ inválido.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('masks the CNPJ while typing, letters included', async () => {
    renderPage(<NewCompanyPage />)

    await userEvent.type(screen.getByLabelText(/CNPJ/), '12abc34501de35')

    expect(screen.getByLabelText(/CNPJ/)).toHaveValue('12.ABC.345/01DE-35')
  })

  it('shows a CNPJ conflict from the API under the CNPJ field and keeps the data', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(409, { code: 'CONFLICT', message: 'Já existe.', fieldErrors: [{ field: 'cnpj', message: 'Já existe uma empresa com este CNPJ.' }] }),
    )
    renderPage(<NewCompanyPage />)

    await userEvent.type(screen.getByLabelText(/Razão social/), 'Padaria Central')
    await userEvent.type(screen.getByLabelText(/CNPJ/), '12abc34501de35')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar empresa' }))

    expect(await screen.findByText('Já existe uma empresa com este CNPJ.')).toBeInTheDocument()
    expect(screen.getByLabelText(/Razão social/)).toHaveValue('Padaria Central')
  })
})
