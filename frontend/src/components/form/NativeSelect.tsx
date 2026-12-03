import type { ComponentProps } from 'react'

import { cn } from '@/lib/utils'

/**
 * Native `<select>` styled like the project inputs. Phones open the platform picker, and it stays
 * fully keyboard and screen-reader accessible without extra JavaScript.
 */
export function NativeSelect({ className, ...props }: ComponentProps<'select'>) {
  return (
    <select
      className={cn(
        'h-9 w-full rounded-md border border-input bg-card px-2.5 text-sm shadow-xs outline-none',
        'focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50',
        'aria-invalid:border-destructive disabled:cursor-not-allowed disabled:opacity-50',
        className,
      )}
      {...props}
    />
  )
}
