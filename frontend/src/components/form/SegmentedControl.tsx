import { ToggleGroup } from 'radix-ui'

import { cn } from '@/lib/utils'

export interface SegmentOption {
  value: string
  label: string
}

interface SegmentedControlProps {
  value: string
  onValueChange: (value: string) => void
  options: SegmentOption[]
  disabled?: boolean
  className?: string
  'aria-label'?: string
  'aria-labelledby'?: string
  'aria-describedby'?: string
}

/**
 * Segmented choice for a few mutually exclusive options (e.g. Sim · Não · Não informado): every
 * option visible, the selected one filled. Keyboard: arrow keys move, Space/Enter select.
 */
export function SegmentedControl({ value, onValueChange, options, disabled, className, ...aria }: SegmentedControlProps) {
  return (
    <ToggleGroup.Root type="single" value={value} disabled={disabled} {...aria}
      onValueChange={(next) => next && onValueChange(next)}
      className={cn('inline-grid auto-cols-fr grid-flow-col overflow-hidden rounded-md border bg-card', className)}>
      {options.map((option) => (
        <ToggleGroup.Item key={option.value} value={option.value}
          className={cn(
            'min-h-9 border-l px-4 py-1.5 text-sm text-foreground transition-colors first:border-l-0 hover:bg-accent',
            'focus-visible:relative focus-visible:z-10 focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none',
            'disabled:cursor-not-allowed disabled:opacity-50',
            'data-[state=on]:border-primary data-[state=on]:bg-primary data-[state=on]:font-medium data-[state=on]:text-primary-foreground',
          )}>
          {option.label}
        </ToggleGroup.Item>
      ))}
    </ToggleGroup.Root>
  )
}
