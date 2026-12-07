import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { MemoryRouter } from 'react-router-dom'

import { SegmentedControl } from '@/components/form/SegmentedControl'
import { RecordChip, RecordHeader } from './RecordHeader'
import { pickActiveSection } from './active-section'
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
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('links every section and marks the first one as current', () => {
    render(<SectionNav sections={[{ id: 'dados', label: 'Dados do exame' }, { id: 'historico', label: 'Histórico' }]} />)

    expect(screen.getByRole('link', { name: 'Dados do exame' })).toHaveAttribute('aria-current', 'true')
    expect(screen.getByRole('link', { name: 'Histórico' })).toHaveAttribute('href', '#historico')
  })

  it('highlights the last section whose top reached the reading line', () => {
    expect(pickActiveSection([100, 600, 1200], 240, false)).toBe(0)
    expect(pickActiveSection([-500, 180, 900], 240, false)).toBe(1)
    expect(pickActiveSection([-900, -300, 240], 240, false)).toBe(2)
  })

  it('highlights the last section at the bottom of the page, even when it is too short to reach the reading line', () => {
    expect(pickActiveSection([-1400, -600, 500], 240, true)).toBe(2)
    expect(pickActiveSection([], 240, true)).toBe(-1)
  })

  it('follows the page scroll', () => {
    vi.stubGlobal('requestAnimationFrame', (callback: FrameRequestCallback) => {
      callback(0)
      return 0 // the frame already ran, so none is pending
    })
    render(
      <>
        <SectionNav sections={[{ id: 'conclusao', label: 'Conclusão' }, { id: 'integracao', label: 'Integração' }]} />
        <section id="conclusao" />
        <section id="integracao" />
      </>,
    )
    const placeAt = (id: string, top: number) =>
      vi.spyOn(document.getElementById(id)!, 'getBoundingClientRect').mockReturnValue({ top } as DOMRect)
    placeAt('conclusao', -200)
    placeAt('integracao', 500)
    vi.spyOn(document.documentElement, 'scrollHeight', 'get').mockReturnValue(2000)
    vi.stubGlobal('innerHeight', 900)
    vi.stubGlobal('scrollY', 1100)

    act(() => {
      window.dispatchEvent(new Event('scroll'))
    })
    expect(screen.getByRole('link', { name: 'Integração' })).toHaveAttribute('aria-current', 'true')
  })

  it('keeps a clicked section highlighted until the user scrolls by hand', async () => {
    vi.stubGlobal('requestAnimationFrame', (callback: FrameRequestCallback) => {
      callback(0)
      return 0 // the frame already ran, so none is pending
    })
    render(
      <>
        <SectionNav sections={[{ id: 'conclusao', label: 'Conclusão' }, { id: 'integracao', label: 'Integração' }]} />
        <section id="conclusao" />
        <section id="integracao" />
      </>,
    )
    const conclusion = document.getElementById('conclusao')!
    conclusion.scrollIntoView = vi.fn()
    vi.spyOn(conclusion, 'getBoundingClientRect').mockReturnValue({ top: 120 } as DOMRect)
    vi.spyOn(document.getElementById('integracao')!, 'getBoundingClientRect').mockReturnValue({ top: 500 } as DOMRect)
    vi.spyOn(document.documentElement, 'scrollHeight', 'get').mockReturnValue(2000)
    vi.stubGlobal('innerHeight', 900)
    vi.stubGlobal('scrollY', 1100)

    await userEvent.click(screen.getByRole('link', { name: 'Conclusão' }))
    act(() => {
      window.dispatchEvent(new Event('scroll'))
    })
    expect(conclusion.scrollIntoView).toHaveBeenCalled()
    expect(screen.getByRole('link', { name: 'Conclusão' })).toHaveAttribute('aria-current', 'true')

    act(() => {
      window.dispatchEvent(new Event('wheel'))
    })
    expect(screen.getByRole('link', { name: 'Integração' })).toHaveAttribute('aria-current', 'true')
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
