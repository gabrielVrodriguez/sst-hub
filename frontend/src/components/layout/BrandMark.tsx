import mark from '@/assets/brand/sst-hub-mark.png'
import { cn } from '@/lib/utils'

/** SST Hub product mark (teal flame with light stripes), shown at its natural aspect ratio. */
export function BrandMark({ className }: { className?: string }) {
  return <img src={mark} alt="" aria-hidden="true" draggable={false} className={cn('object-contain', className)} />
}

/** Product name set in the brand teal, next to the mark. */
export function Wordmark({ className }: { className?: string }) {
  return <span className={cn('font-bold tracking-tight text-brand', className)}>SST Hub</span>
}
