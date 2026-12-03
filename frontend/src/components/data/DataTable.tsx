import type { ReactNode } from 'react'

import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { cn } from '@/lib/utils'

export interface Column<T> {
  header: string
  cell: (row: T) => ReactNode
  className?: string
}

interface DataTableProps<T> {
  rows: T[]
  columns: Column<T>[]
  rowKey: (row: T) => string | number
  /** Compact card used below the `md` breakpoint, so phones never need horizontal page scrolling. */
  renderCard: (row: T) => ReactNode
  caption: string
}

/** Operational list: a table on desktop, a card list on narrow viewports. */
export function DataTable<T>({ rows, columns, rowKey, renderCard, caption }: DataTableProps<T>) {
  return (
    <>
      <div className="hidden overflow-x-auto rounded-md border bg-card md:block">
        <Table>
          <caption className="sr-only">{caption}</caption>
          <TableHeader>
            <TableRow>
              {columns.map((column) => (
                <TableHead key={column.header} className={column.className}>
                  {column.header}
                </TableHead>
              ))}
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.map((row) => (
              <TableRow key={rowKey(row)}>
                {columns.map((column) => (
                  <TableCell key={column.header} className={cn('py-2.5', column.className)}>
                    {column.cell(row)}
                  </TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      <ul className="space-y-2 md:hidden" aria-label={caption}>
        {rows.map((row) => (
          <li key={rowKey(row)} className="rounded-md border bg-card p-3">
            {renderCard(row)}
          </li>
        ))}
      </ul>
    </>
  )
}
