import { ChevronLeft, ChevronRight } from 'lucide-react'

import { Button } from '@/components/ui/button'

interface PaginationBarProps {
  page: number
  size: number
  totalItems: number
  totalPages: number
  onPageChange: (page: number) => void
}

/** "Showing X–Y of Z" plus previous/next controls (zero-based pages). */
export function PaginationBar({ page, size, totalItems, totalPages, onPageChange }: PaginationBarProps) {
  if (totalItems === 0) return null
  const first = page * size + 1
  const last = Math.min(totalItems, (page + 1) * size)
  return (
    <nav aria-label="Paginação" className="flex flex-col items-center justify-between gap-2 pt-3 text-sm sm:flex-row">
      <p className="text-muted-foreground">
        Mostrando {first}–{last} de {totalItems}
      </p>
      <div className="flex items-center gap-2">
        <Button variant="outline" size="sm" onClick={() => onPageChange(page - 1)} disabled={page <= 0}>
          <ChevronLeft aria-hidden="true" />
          Anterior
        </Button>
        <span className="text-muted-foreground tabular-nums">
          {page + 1} / {Math.max(totalPages, 1)}
        </span>
        <Button variant="outline" size="sm" onClick={() => onPageChange(page + 1)} disabled={page + 1 >= totalPages}>
          Próxima
          <ChevronRight aria-hidden="true" />
        </Button>
      </div>
    </nav>
  )
}
