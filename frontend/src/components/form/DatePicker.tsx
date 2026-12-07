import { CalendarIcon } from 'lucide-react'
import { useState } from 'react'
import { ptBR } from 'react-day-picker/locale'

import { Button } from '@/components/ui/button'
import { Calendar } from '@/components/ui/calendar'
import { Input } from '@/components/ui/input'
import { Popover, PopoverAnchor, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { formatDate, parseTypedDate, maskDate } from '@/lib/dates'
import { cn } from '@/lib/utils'

interface DatePickerProps {
  id?: string
  /** ISO date (yyyy-MM-dd) or '' when empty or incomplete, as the API expects. */
  value: string
  onChange: (value: string) => void
  /** Inclusive bounds for the calendar, ISO dates (typed dates are validated by the form). */
  min?: string
  max?: string
  /** Month and year dropdowns for dates far from today (e.g. birth dates). */
  yearRange?: { from: number; to: number }
  invalid?: boolean
  disabled?: boolean
  'aria-describedby'?: string
}

const fromIso = (iso: string) => {
  const [year, month, day] = iso.split('-').map(Number)
  return new Date(year, month - 1, day)
}
const toIso = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`

/**
 * Design-system date field: type dd/mm/aaaa or pick the date in a pt-BR calendar. Holds the
 * typed text while it is incomplete and reports '' until it is a real date.
 */
export function DatePicker({ id, value, onChange, min, max, yearRange, invalid, disabled, ...aria }: DatePickerProps) {
  const [open, setOpen] = useState(false)
  const [draft, setDraft] = useState<string | null>(null)
  const text = draft ?? (value ? formatDate(value) : '')
  const selected = value ? fromIso(value) : undefined
  const disabledDays = [
    ...(min ? [{ before: fromIso(min) }] : []),
    ...(max ? [{ after: fromIso(max) }] : []),
  ]

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverAnchor asChild>
        <div className="relative">
          <Input
            id={id}
            value={text}
            disabled={disabled}
            inputMode="numeric"
            autoComplete="off"
            placeholder="dd/mm/aaaa"
            aria-invalid={invalid || undefined}
            aria-describedby={aria['aria-describedby']}
            className="h-9 pr-10 tabular-nums"
            onChange={(event) => {
              const masked = maskDate(event.target.value)
              const iso = parseTypedDate(masked)
              setDraft(iso ? null : masked)
              onChange(iso)
            }}
          />
          <PopoverTrigger asChild>
            <Button type="button" variant="ghost" size="icon" disabled={disabled} aria-label="Abrir calendário"
              className={cn('absolute top-1/2 right-1 size-7 -translate-y-1/2 text-muted-foreground')}>
              <CalendarIcon aria-hidden="true" />
            </Button>
          </PopoverTrigger>
        </div>
      </PopoverAnchor>
      <PopoverContent className="w-auto p-0" align="start">
        <Calendar
          mode="single"
          locale={ptBR}
          selected={selected}
          defaultMonth={selected ?? (min ? fromIso(min) : undefined)}
          disabled={disabledDays}
          captionLayout={yearRange ? 'dropdown' : 'label'}
          startMonth={yearRange ? new Date(yearRange.from, 0) : undefined}
          endMonth={yearRange ? new Date(yearRange.to, 11) : undefined}
          onSelect={(date) => {
            if (!date) return
            setDraft(null)
            onChange(toIso(date))
            setOpen(false)
          }}
          autoFocus
        />
      </PopoverContent>
    </Popover>
  )
}
