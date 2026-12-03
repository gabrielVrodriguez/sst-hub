import { Activity, LayoutDashboard, type LucideIcon } from 'lucide-react'

export interface NavigationItem {
  label: string
  to: string
  icon: LucideIcon
}

/** Primary navigation. Business modules are added here as they are implemented. */
export const navigationItems: NavigationItem[] = [
  { label: 'Visão geral', to: '/', icon: LayoutDashboard },
  { label: 'Status do sistema', to: '/status', icon: Activity },
]
