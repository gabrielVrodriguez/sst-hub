import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { cn } from '@/lib/utils'

export interface SelectOption {
  value: string
  label: string
}

interface SelectFieldProps {
  id?: string
  /** '' means "nothing selected" (or the `emptyLabel` option when given). */
  value: string
  onValueChange: (value: string) => void
  options: SelectOption[]
  /** Text shown when nothing is selected. */
  placeholder?: string
  /** Adds a first option that clears the selection (e.g. "Todos os status"). */
  emptyLabel?: string
  invalid?: boolean
  disabled?: boolean
  className?: string
  'aria-label'?: string
  'aria-describedby'?: string
}

// Radix Select reserves the empty string, so the clearing option uses an internal value.
const EMPTY = '__empty__'

/** Design-system select (Radix): same look in every browser, keyboard and touch friendly. */
export function SelectField({
  id, value, onValueChange, options, placeholder, emptyLabel, invalid, disabled, className, ...aria
}: SelectFieldProps) {
  const current = value === '' ? (emptyLabel ? EMPTY : '') : value
  return (
    <Select value={current} onValueChange={(next) => onValueChange(next === EMPTY ? '' : next)} disabled={disabled}>
      <SelectTrigger id={id} aria-invalid={invalid || undefined} aria-label={aria['aria-label']}
        aria-describedby={aria['aria-describedby']} className={cn('h-9 w-full', className)}>
        <SelectValue placeholder={placeholder} />
      </SelectTrigger>
      <SelectContent position="popper" className="max-h-72">
        {emptyLabel && <SelectItem value={EMPTY}>{emptyLabel}</SelectItem>}
        {options.map((option) => <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>)}
      </SelectContent>
    </Select>
  )
}
