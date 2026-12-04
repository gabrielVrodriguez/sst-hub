import { screen } from '@testing-library/react'

import { jsonResponse, renderPage } from '@/test/render'
import { EmployeeExams } from './EmployeeExams'

describe('EmployeeExams', () => {
  const fetchMock = vi.fn<typeof fetch>()
  beforeEach(() => { fetchMock.mockReset(); vi.stubGlobal('fetch', fetchMock) })
  afterEach(() => vi.unstubAllGlobals())

  it('lists the employee exams and links scheduling with the employee preselected', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { items: [{ id: 5, employeeId: 10, employeeName: 'Ana', companyId: 1, companyLegalName: 'Alfa',
      examType: 'PERIODIC', scheduledDate: '2026-12-10', status: 'RESULT_PENDING' }], page: 0, size: 10, totalItems: 1, totalPages: 1 }))

    renderPage(<EmployeeExams employeeId={10} />)

    expect(await screen.findByText('Periódico')).toBeInTheDocument()
    expect(screen.getByText('Aguardando resultado')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Agendar exame/ })).toHaveAttribute('href', '/exames/novo?funcionario=10')
    expect(fetchMock).toHaveBeenCalledWith('/sst-hub-backend/api/exams?employeeId=10&size=10', expect.anything())
  })

  it('states when the employee has no exams', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { items: [], page: 0, size: 10, totalItems: 0, totalPages: 0 }))

    renderPage(<EmployeeExams employeeId={10} />)

    expect(await screen.findByText('Nenhum exame registrado para este funcionário.')).toBeInTheDocument()
  })
})
