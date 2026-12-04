/** Formats an ISO date (yyyy-MM-dd) as dd/MM/yyyy without time-zone shifts. */
export function formatDate(isoDate: string | undefined): string {
  if (!isoDate) return '—'
  const [year, month, day] = isoDate.split('-')
  return `${day}/${month}/${year}`
}

/** Today's date in the browser as ISO yyyy-MM-dd. */
export function todayIso(): string {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

/** Adds whole years to an ISO date. */
export function addYears(isoDate: string, years: number): string {
  const [year, month, day] = isoDate.split('-')
  return `${Number(year) + years}-${month}-${day}`
}

const seconds = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })

/** A duration in milliseconds: "41 ms" below one second, "2,0 s" above. */
export function formatDuration(ms: number): string {
  return ms < 1000 ? `${ms} ms` : `${seconds.format(ms / 1000)} s`
}

/** Keeps digits and inserts the slashes: "01012013" -> "01/01/2013". */
export function maskDate(text: string): string {
  const digits = text.replace(/\D/g, '').slice(0, 8)
  return [digits.slice(0, 2), digits.slice(2, 4), digits.slice(4, 8)].filter(Boolean).join('/')
}

/** A complete, existing dd/MM/aaaa date as ISO, or '' otherwise. */
export function parseTypedDate(text: string): string {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(text)
  if (!match) return ''
  const [, day, month, year] = match.map(Number)
  const date = new Date(year, month - 1, day)
  return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day
    ? `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
    : ''
}
