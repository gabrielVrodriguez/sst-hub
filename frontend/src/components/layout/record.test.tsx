import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { MemoryRouter } from 'react-router-dom'

import { SegmentedControl } from '@/components/form/SegmentedControl'
import { RecordChip, RecordHeader } from './RecordHeader'
import { SectionNav } from './SectionNav'

describe('RecordHeader', () => {
  it('shows the kind, the name, the code, the chips and a way back', () => {
    render(
      <MemoryRouter>
        <RecordHeader eyebrow="Funcionário" title="Ana Souza" code="#10" backTo="/funcionarios" backLabel="Voltar para funcionários"
          chips={<RecordChip label="Empresa">Alfa Ltda</RecordChip>} actions={<button type="button">Editar</button>} />
      </MemoryRouter>,
    )

    expect(screen.getByText('Funcionário')).toBeInTheDocument()
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Ana Souza#10')
    expect(screen.getByText('Alfa Ltda')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Voltar para funcionários' })).toHaveAttribute('href', '/funcionarios')
    expect(screen.getByRole('button', { name: 'Editar' })).toBeInTheDocument()
  })
})

describe('SectionNav', () => {
  it('links every section and marks the first one as current', () => {
    render(<SectionNav sections={[{ id: 'dados', label: 'Dados do exame' }, { id: 'historico', label: 'Histórico' }]} />)

    expect(screen.getByRole('link', { name: 'Dados do exame' })).toHaveAttribute('aria-current', 'true')
    expect(screen.getByRole('link', { name: 'Histórico' })).toHaveAttribute('href', '#historico')
  })
})

function Harness() {
  const [value, setValue] = useState('NO_INFO')
  return (
    <>
      <SegmentedControl aria-label="Doador" value={value} onValueChange={setValue}
        options={[{ value: 'YES', label: 'Sim' }, { value: 'NO', label: 'Não' }, { value: 'NO_INFO', label: 'Não informado' }]} />
      <output>{value}</output>
    </>
  )
}

describe('SegmentedControl', () => {
  it('selects with a click and keeps one option always selected', async () => {
    render(<Harness />)
    expect(screen.getByRole('radio', { name: 'Não informado' })).toHaveAttribute('aria-checked', 'true')

    await userEvent.click(screen.getByRole('radio', { name: 'Sim' }))
    expect(screen.getByText('YES')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('radio', { name: 'Sim' }))
    expect(screen.getByText('YES')).toBeInTheDocument()
  })

  it('is keyboard operable', async () => {
    render(<Harness />)
    await userEvent.click(screen.getByRole('radio', { name: 'Sim' }))

    await userEvent.keyboard('{ArrowRight}{Enter}')

    expect(screen.getByText('NO')).toBeInTheDocument()
  })
})
