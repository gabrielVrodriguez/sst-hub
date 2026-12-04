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
