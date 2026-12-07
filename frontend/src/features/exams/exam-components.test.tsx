import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'

import { ActionDialog } from '@/components/feedback/ActionDialog'
import { ConclusionBadge } from '@/components/status/ConclusionBadge'
import { ExamStatusBadge } from '@/components/status/ExamStatusBadge'
import { formatDuration } from '@/lib/dates'
import { EXAM_STATUSES, EXAM_STATUS_LABELS } from './labels'

describe('ExamStatusBadge', () => {
  it.each(EXAM_STATUSES)('shows the pt-BR label for %s', (status) => {
    render(<ExamStatusBadge status={status} />)
    expect(screen.getByText(EXAM_STATUS_LABELS[status])).toBeInTheDocument()
  })
})

describe('ConclusionBadge', () => {
  it.each([['FIT', 'Apto'], ['UNFIT', 'Inapto']] as const)('shows %s as "%s"', (conclusion, label) => {
    render(<ConclusionBadge conclusion={conclusion} />)
    expect(screen.getByText(label)).toBeInTheDocument()
  })
})

describe('formatDuration', () => {
  it('uses milliseconds below one second and pt-BR seconds above', () => {
    expect(formatDuration(41)).toBe('41 ms')
    expect(formatDuration(2009)).toBe('2,0 s')
  })
})

function Harness({ onConfirm }: { onConfirm: () => Promise<string | void> }) {
  const [open, setOpen] = useState(true)
  return (
    <>
      <p>{open ? 'aberto' : 'fechado'}</p>
      <ActionDialog open={open} onOpenChange={setOpen} title="Cancelar exame" confirmLabel="Cancelar exame" onConfirm={onConfirm} />
    </>
  )
}

describe('ActionDialog', () => {
  it('closes after a successful confirmation', async () => {
    const onConfirm = vi.fn(async () => undefined)
    render(<Harness onConfirm={onConfirm} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar exame' }))

    expect(onConfirm).toHaveBeenCalled()
    expect(await screen.findByText('fechado')).toBeInTheDocument()
  })

  it('stays open and shows the message returned by local validation', async () => {
    render(<Harness onConfirm={async () => 'Informe o motivo.'} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar exame' }))

    expect(await screen.findByText('Informe o motivo.')).toBeInTheDocument()
    expect(screen.getByText('aberto')).toBeInTheDocument()
  })

  it('stays open and shows API errors', async () => {
    render(<Harness onConfirm={async () => { throw new Error('O exame foi alterado por outra operação.') }} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar exame' }))

    expect(await screen.findByText('O exame foi alterado por outra operação.')).toBeInTheDocument()
  })
})
