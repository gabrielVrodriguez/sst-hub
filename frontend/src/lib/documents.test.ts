import { isValidCnpj, isValidCpf, maskCnpjInput, maskCpfInput, normalizeCnpj } from './documents'

describe('CNPJ', () => {
  it.each(['11222333000181', '45723174000110', '12ABC34501DE35', 'ABCDEFGHIJKL80', '00000000000Z49', 'SST00000000140', '12.abc.345/01de-35'])(
    'accepts valid CNPJ %s (numeric and alphanumeric)',
    (cnpj) => expect(isValidCnpj(cnpj)).toBe(true),
  )

  it.each(['11.222.333/0001-80', '11.222.333/0001-91', '12.ABC.345/01DE-3A', '11.111.111/1111-11', '00000000000000', '1122233300018', ''])(
    'rejects invalid CNPJ %s',
    (cnpj) => expect(isValidCnpj(cnpj)).toBe(false),
  )

  it('normalizes punctuation and letter case', () => {
    expect(normalizeCnpj('12.abc.345/01de-35')).toBe('12ABC34501DE35')
  })

  it('masks progressively while typing, keeping letters', () => {
    expect(maskCnpjInput('12a')).toBe('12.A')
    expect(maskCnpjInput('12abc34501de35')).toBe('12.ABC.345/01DE-35')
    expect(maskCnpjInput('11222333000181999')).toBe('11.222.333/0001-81')
  })
})

describe('CPF', () => {
  it.each(['52998224725', '11144477735', '12345678909', '98765432100', '390.533.447-05'])('accepts valid CPF %s', (cpf) =>
    expect(isValidCpf(cpf)).toBe(true),
  )

  it.each(['529.982.247-24', '529.982.247-15', '111.111.111-11', '5299822472', ''])('rejects invalid CPF %s', (cpf) =>
    expect(isValidCpf(cpf)).toBe(false),
  )

  it('masks progressively while typing', () => {
    expect(maskCpfInput('5299')).toBe('529.9')
    expect(maskCpfInput('52998224725')).toBe('529.982.247-25')
  })
})
