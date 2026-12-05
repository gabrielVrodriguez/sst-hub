import { PanelLeftClose, PanelLeftOpen } from 'lucide-react'

import { useSidebar } from '@/components/ui/sidebar'
import { cn } from '@/lib/utils'
import { BrandMark } from './BrandMark'

/**
 * The product mark doubles as the sidebar toggle: hovering or focusing it reveals the
 * expand/collapse icon in its place, and clicking toggles the navigation.
 */
export function SidebarBrandToggle() {
  const { state, toggleSidebar, isMobile, setOpenMobile } = useSidebar()
  const collapsed = state === 'collapsed' && !isMobile
  const label = isMobile ? 'Fechar navegação' : collapsed ? 'Expandir navegação' : 'Recolher navegação'
  const Icon = collapsed ? PanelLeftOpen : PanelLeftClose

  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      onClick={(event) => {
        event.stopPropagation()
        if (isMobile) setOpenMobile(false)
        else toggleSidebar()
      }}
      className="group/brand relative grid size-8 shrink-0 place-items-center rounded-md focus-visible:ring-2 focus-visible:ring-sidebar-ring focus-visible:outline-none"
    >
      <BrandMark className="h-8 w-7 transition-opacity group-hover/brand:opacity-0 group-focus-visible/brand:opacity-0" />
      <span
        aria-hidden="true"
        className={cn(
          'absolute inset-0 grid place-items-center rounded-md bg-sidebar-accent text-sidebar-accent-foreground opacity-0 transition-opacity',
          'group-hover/brand:opacity-100 group-focus-visible/brand:opacity-100',
        )}
      >
        <Icon className="size-4" />
      </span>
    </button>
  )
}
