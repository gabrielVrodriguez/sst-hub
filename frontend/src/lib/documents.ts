/**
 * CNPJ and CPF helpers mirroring the backend rules (same algorithms and test cases).
 *
 * CNPJ: 12 characters [A-Z0-9] + 2 numeric check digits (IN RFB 2.229/2024); each check digit is
 * modulo 11 over character values (char code - 48), weights 2..9 cycling from the right. For a
 * numeric CNPJ this is the classic algorithm.
 */

const CNPJ_SHAPE = /^[0-9A-Z]{12}[0-9]{2}$/
const CPF_SHAPE = /^[0-9]{11}$/

/** Removes punctuation and upper-cases letters. */
export function normalizeCnpj(value: string): string {
  return value.replace(/[.\-/\s]/g, '').toUpperCase()
}

export function normalizeCpf(value: string): string {
  return value.replace(/[.\-\s]/g, '')
}

function allSame(value: string): boolean {
  return value.split('').every((char) => char === value[0])
}

function cnpjCheckDigit(chars: string): number {
  let sum = 0
  let weight = 2
  for (let i = chars.length - 1; i >= 0; i--) {
    sum += (chars.charCodeAt(i) - 48) * weight
    weight = weight === 9 ? 2 : weight + 1
  }
  const remainder = sum % 11
  return remainder < 2 ? 0 : 11 - remainder
}

export function isValidCnpj(value: string): boolean {
  const cnpj = normalizeCnpj(value)
  if (!CNPJ_SHAPE.test(cnpj) || allSame(cnpj)) return false
  const first = cnpjCheckDigit(cnpj.slice(0, 12))
  const second = cnpjCheckDigit(cnpj.slice(0, 12) + first)
  return Number(cnpj[12]) === first && Number(cnpj[13]) === second
}

function cpfCheckDigit(digits: string): number {
  let sum = 0
  for (let i = 0; i < digits.length; i++) {
    sum += Number(digits[i]) * (digits.length + 1 - i)
  }
  const remainder = (sum * 10) % 11
  return remainder === 10 ? 0 : remainder
}

export function isValidCpf(value: string): boolean {
  const cpf = normalizeCpf(value)
  if (!CPF_SHAPE.test(cpf) || allSame(cpf)) return false
  return Number(cpf[9]) === cpfCheckDigit(cpf.slice(0, 9)) && Number(cpf[10]) === cpfCheckDigit(cpf.slice(0, 10))
}

/** Progressive input mask `XX.XXX.XXX/XXXX-00`, accepting letters in the first 12 positions. */
export function maskCnpjInput(value: string): string {
  const chars = normalizeCnpj(value).replace(/[^0-9A-Z]/g, '').slice(0, 14)
  const parts = [chars.slice(0, 2), chars.slice(2, 5), chars.slice(5, 8), chars.slice(8, 12), chars.slice(12, 14)]
  let masked = parts[0]
  if (parts[1]) masked += '.' + parts[1]
  if (parts[2]) masked += '.' + parts[2]
  if (parts[3]) masked += '/' + parts[3]
  if (parts[4]) masked += '-' + parts[4]
  return masked
}

/** Progressive input mask `000.000.000-00`. */
export function maskCpfInput(value: string): string {
  const digits = value.replace(/\D/g, '').slice(0, 11)
  const parts = [digits.slice(0, 3), digits.slice(3, 6), digits.slice(6, 9), digits.slice(9, 11)]
  let masked = parts[0]
  if (parts[1]) masked += '.' + parts[1]
  if (parts[2]) masked += '.' + parts[2]
  if (parts[3]) masked += '-' + parts[3]
  return masked
}
