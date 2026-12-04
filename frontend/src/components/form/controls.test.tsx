import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'

import { maskDate, parseTypedDate } from '@/lib/dates'
import { DatePicker } from './DatePicker'
import { SelectField } from './SelectField'

describe('typed dates', () => {
  it('masks digits as dd/mm/aaaa', () => {
    expect(maskDate('01012013')).toBe('01/01/2013')
    expect(maskDate('3a1/')).toBe('31')
    expect(maskDate('010120139999')).toBe('01/01/2013')
  })

  it('accepts only complete, existing dates', () => {
    expect(parseTypedDate('29/02/2024')).toBe('2024-02-29')
    expect(parseTypedDate('29/02/2023')).toBe('')
    expect(parseTypedDate('01/01/20')).toBe('')
  })
})

function DateHarness({ initial = '' }: { initial?: string }) {
  const [value, setValue] = useState(initial)
  return (
    <>
      <label htmlFor="when">Data</label>
      <DatePicker id="when" value={value} onChange={setValue} min="2026-12-01" />
      <output>{value || 'vazio'}</output>
    </>
  )
}

describe('DatePicker', () => {
  it('reports the ISO date once the typed date is complete', async () => {
    render(<DateHarness />)

    await userEvent.type(screen.getByLabelText('Data'), '1012')
    expect(screen.getByText('vazio')).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Data'), '2026')

    expect(screen.getByLabelText('Data')).toHaveValue('10/12/2026')
    expect(screen.getByText('2026-12-10')).toBeInTheDocument()
  })

  it('picks a day in the pt-BR calendar', async () => {
    render(<DateHarness initial="2026-12-10" />)

    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendário' }))
    expect(await screen.findByText(/dezembro/i)).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /15 de dezembro/i }))

    expect(screen.getByText('2026-12-15')).toBeInTheDocument()
    expect(screen.getByLabelText('Data')).toHaveValue('15/12/2026')
  })
})

function SelectHarness() {
  const [value, setValue] = useState('')
  return (
    <>
      <SelectField aria-label="Status" value={value} onValueChange={setValue} emptyLabel="Todos"
        options={[{ value: 'OPEN', label: 'Aberto' }, { value: 'DONE', label: 'Concluído' }]} />
      <output>{value || 'nenhum'}</output>
    </>
  )
}

describe('SelectField', () => {
  it('selects an option and clears it with the empty option', async () => {
    render(<SelectHarness />)
    expect(screen.getByLabelText('Status')).toHaveTextContent('Todos')

    await userEvent.click(screen.getByLabelText('Status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Concluído' }))
    expect(screen.getByText('DONE')).toBeInTheDocument()

    await userEvent.click(screen.getByLabelText('Status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Todos' }))
    expect(screen.getByText('nenhum')).toBeInTheDocument()
  })
})
