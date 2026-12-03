import { render, screen } from '@testing-library/react'

import { DataTable } from './DataTable'
import { PaginationBar } from './PaginationBar'

describe('DataTable', () => {
  it('renders the same rows as a table (desktop) and as cards (mobile)', () => {
    render(
      <DataTable
        caption="Empresas"
        rows={[{ id: 1, name: 'Alfa Ltda' }]}
        rowKey={(row) => row.id}
        columns={[{ header: 'Razão social', cell: (row) => row.name }]}
        renderCard={(row) => <span>card {row.name}</span>}
      />,
    )

    expect(screen.getByRole('columnheader', { name: 'Razão social' })).toBeInTheDocument()
    expect(screen.getByRole('cell', { name: 'Alfa Ltda' })).toBeInTheDocument()
    expect(screen.getByText('card Alfa Ltda')).toBeInTheDocument()
  })
})

describe('PaginationBar', () => {
  it('shows the range and disables navigation at the edges', () => {
    render(<PaginationBar page={0} size={20} totalItems={25} totalPages={2} onPageChange={() => {}} />)

    expect(screen.getByText('Mostrando 1–20 de 25')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Anterior/ })).toBeDisabled()
    expect(screen.getByRole('button', { name: /Próxima/ })).toBeEnabled()
  })

  it('renders nothing for an empty list', () => {
    const { container } = render(<PaginationBar page={0} size={20} totalItems={0} totalPages={0} onPageChange={() => {}} />)
    expect(container).toBeEmptyDOMElement()
  })
})
