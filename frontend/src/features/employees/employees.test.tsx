import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { jsonResponse, renderPage } from '@/test/render'
import { EmployeesPage } from './EmployeesPage'
import { NewEmployeePage } from './NewEmployeePage'

const COMPANY = { id: 1, legalName: 'Metalúrgica Exemplo Ltda', cnpj: '11.222.333/0001-81' }
const page = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: items.length ? 1 : 0 })

/** Routes fetch calls by URL so components that load several resources can be tested together. */
function routeFetch(fetchMock: ReturnType<typeof vi.fn<typeof fetch>>, routes: Record<string, () => Response>) {
  fetchMock.mockImplementation(async (input) => {
    const url = String(input)
    const match = Object.keys(routes).find((prefix) => url.startsWith(prefix))
    if (!match) throw new Error(`unexpected request ${url}`)
    return routes[match]()
  })
}

describe('EmployeesPage', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })
  afterEach(() => vi.unstubAllGlobals())

  it('filters by the company in the URL and shows only masked CPFs', async () => {
    routeFetch(fetchMock, {
      '/sst-hub-backend/api/employees': () =>
        jsonResponse(200, page([{ id: 5, fullName: 'Ana Souza', maskedCpf: '***.982.247-**', companyId: 1, companyLegalName: COMPANY.legalName,
          jobTitle: 'Soldadora', department: 'Produção', admissionDate: '2020-01-06' }])),
      '/sst-hub-backend/api/companies/1': () => jsonResponse(200, COMPANY),
    })

    renderPage(<EmployeesPage />, { path: '/funcionarios', route: '/funcionarios?empresa=1' })

    const table = await screen.findByRole('table')
    expect(within(table).getByText('***.982.247-**')).toBeInTheDocument()
    expect(within(table).getByText('06/01/2020')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/employees?companyId=1&page=0&size=20', expect.anything())
    await waitFor(() => expect(screen.getByRole('combobox')).toHaveTextContent(COMPANY.legalName))
  })
})

describe('NewEmployeePage', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    routeFetch(fetchMock, { '/sst-hub-backend/api/companies/1': () => jsonResponse(200, COMPANY) })
  })
  afterEach(() => vi.unstubAllGlobals())

  async function fillValidEmployee() {
    await userEvent.type(screen.getByLabelText(/CPF/), '52998224725')
    await userEvent.type(screen.getByLabelText(/Nome completo/), 'Joana Jovem')
    await userEvent.type(screen.getByLabelText(/Cargo/), 'Aprendiz')
    await userEvent.type(screen.getByLabelText(/Setor/), 'Administração')
  }

  it('preselects the company from the URL and masks the CPF', async () => {
    renderPage(<NewEmployeePage />, { path: '/funcionarios/novo', route: '/funcionarios/novo?empresa=1' })

    const combobox = await screen.findByRole('combobox')
    await waitFor(() => expect(combobox).toHaveTextContent(COMPANY.legalName))
    await userEvent.type(screen.getByLabelText(/CPF/), '52998224725')
    expect(screen.getByLabelText(/CPF/)).toHaveValue('529.982.247-25')
  })

  it('shows the minimum-age rule on the admission date before calling the API', async () => {
    renderPage(<NewEmployeePage />, { path: '/funcionarios/novo', route: '/funcionarios/novo?empresa=1' })
    await screen.findByRole('combobox')
    await fillValidEmployee()
    await userEvent.type(screen.getByLabelText(/Data de nascimento/), '2013-01-01')
    await userEvent.type(screen.getByLabelText(/Data de admissão/), '2026-12-01')

    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar funcionário' }))

    expect(await screen.findByText('O funcionário deve ter ao menos 14 anos na data de admissão.')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalledWith('/sst-hub-backend/api/employees', expect.anything())
  })

  it('shows a CPF conflict from the API under the CPF field', async () => {
    routeFetch(fetchMock, {
      '/sst-hub-backend/api/companies/1': () => jsonResponse(200, COMPANY),
      '/sst-hub-backend/api/employees': () =>
        jsonResponse(409, { code: 'CONFLICT', message: 'Já existe.', fieldErrors: [{ field: 'cpf', message: 'Já existe um funcionário com este CPF nesta empresa.' }] }),
    })
    renderPage(<NewEmployeePage />, { path: '/funcionarios/novo', route: '/funcionarios/novo?empresa=1' })
    await screen.findByRole('combobox')
    await fillValidEmployee()
    await userEvent.type(screen.getByLabelText(/Data de nascimento/), '1990-05-10')
    await userEvent.type(screen.getByLabelText(/Data de admissão/), '2020-01-06')

    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar funcionário' }))

    expect(await screen.findByText('Já existe um funcionário com este CPF nesta empresa.')).toBeInTheDocument()
  })
})
