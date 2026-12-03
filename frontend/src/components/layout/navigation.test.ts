import { isActiveSection } from './navigation'

describe('isActiveSection', () => {
  it('marks a section active on nested form and detail pages', () => {
    expect(isActiveSection('/funcionarios', '/funcionarios')).toBe(true)
    expect(isActiveSection('/funcionarios', '/funcionarios/42')).toBe(true)
    expect(isActiveSection('/empresas', '/empresas/nova')).toBe(true)
  })

  it('does not confuse sections or treat home as a prefix', () => {
    expect(isActiveSection('/empresas', '/funcionarios/1')).toBe(false)
    expect(isActiveSection('/', '/empresas')).toBe(false)
    expect(isActiveSection('/', '/')).toBe(true)
  })
})
