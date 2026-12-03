import { render, screen } from '@testing-library/react'

import { StatusBadge } from './StatusBadge'

describe('StatusBadge', () => {
  it('labels an available dependency with text, not only color', () => {
    render(<StatusBadge status="UP" />)
    expect(screen.getByText('Disponível')).toBeInTheDocument()
  })

  it('labels an unavailable dependency with text, not only color', () => {
    render(<StatusBadge status="DOWN" />)
    expect(screen.getByText('Indisponível')).toBeInTheDocument()
  })
})
