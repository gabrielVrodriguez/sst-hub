import { FlaskConical, LogOut } from 'lucide-react'

import { SidebarMenuButton } from '@/components/ui/sidebar'
import { useDemoMode } from '@/demo/demo-context'
import { cn } from '@/lib/utils'

/** Enter the read-only demo, or leave it (highlighted while it is active). */
export function DemoMenuItem() {
  const { active, enter, exit } = useDemoMode()
  const label = active ? 'Sair da demonstração' : 'Ver demonstração'
  const Icon = active ? LogOut : FlaskConical
  return (
    <SidebarMenuButton onClick={active ? exit : enter} tooltip={label} aria-label={label}
      className={cn(active && 'bg-warning/15 text-foreground hover:bg-warning/25')}>
      <Icon aria-hidden="true" className={cn(active && 'text-warning')} />
      <span>{label}</span>
    </SidebarMenuButton>
  )
}
