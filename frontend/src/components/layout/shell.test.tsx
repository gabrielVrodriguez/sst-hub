import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

import { ThemeProvider } from '@/components/theme/ThemeProvider'
import { TooltipProvider } from '@/components/ui/tooltip'
import { AppShell } from './AppShell'

function stubMatchMedia(dark = false) {
  vi.stubGlobal('matchMedia', (query: string) => ({
    matches: query.includes('prefers-color-scheme: dark') ? dark : false,
    media: query,
    addEventListener: () => {},
    removeEventListener: () => {},
    addListener: () => {},
    removeListener: () => {},
    onchange: null,
    dispatchEvent: () => false,
  }))
}

function renderShell() {
  return render(
    <ThemeProvider>
      <MemoryRouter>
        <TooltipProvider>
          <AppShell><p>conteúdo</p></AppShell>
        </TooltipProvider>
      </MemoryRouter>
    </ThemeProvider>,
  )
}

const sidebarState = () => document.querySelector('[data-slot="sidebar"][data-state]')?.getAttribute('data-state')

describe('AppShell', () => {
  beforeEach(() => {
    stubMatchMedia()
    window.localStorage.clear()
    document.documentElement.classList.remove('dark')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('the brand mark toggles the navigation, and a click on the empty collapsed rail expands it', async () => {
    renderShell()
    expect(sidebarState()).toBe('expanded')

    const brandToggle = screen.getAllByRole('button', { name: 'Recolher navegação' }).find((button) => !button.hasAttribute('data-sidebar'))
    await userEvent.click(brandToggle as HTMLElement)
    expect(sidebarState()).toBe('collapsed')

    await userEvent.click(document.querySelector('[data-sidebar="content"]') as HTMLElement)
    expect(sidebarState()).toBe('expanded')
  })

  it('has no desktop top bar and keeps the page content', () => {
    renderShell()

    expect(screen.getByText('conteúdo')).toBeInTheDocument()
    expect(screen.queryByText(/Ambiente local/)).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Abrir a navegação' }).closest('header')).toHaveClass('md:hidden')
  })

  it('switches to the dark theme from the sidebar footer and remembers it', async () => {
    renderShell()

    await userEvent.click(screen.getByRole('button', { name: 'Tema: Seguir o sistema' }))
    await userEvent.click(within(await screen.findByRole('menu')).getByRole('menuitemradio', { name: 'Escuro' }))

    expect(document.documentElement).toHaveClass('dark')
    expect(window.localStorage.getItem('sst-hub.theme')).toBe('dark')
  })

  it('follows the operating system by default', () => {
    stubMatchMedia(true)
    renderShell()

    expect(document.documentElement).toHaveClass('dark')
  })
})
