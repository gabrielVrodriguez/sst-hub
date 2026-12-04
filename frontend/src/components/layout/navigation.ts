import { Activity, ArrowLeftRight, Building2, ClipboardList, FileCheck2, LayoutDashboard, Users, type LucideIcon } from 'lucide-react'

export interface NavigationItem {
  label: string
  to: string
  icon: LucideIcon
}

/** Primary navigation. Business modules are added here as they are implemented. */
export const navigationItems: NavigationItem[] = [
  { label: 'Visão geral', to: '/', icon: LayoutDashboard },
  { label: 'Empresas', to: '/empresas', icon: Building2 },
  { label: 'Funcionários', to: '/funcionarios', icon: Users },
  { label: 'Exames', to: '/exames', icon: ClipboardList },
  { label: 'ASOs', to: '/asos', icon: FileCheck2 },
  { label: 'Integração', to: '/integracao', icon: ArrowLeftRight },
  { label: 'Status do sistema', to: '/status', icon: Activity },
]

/** A section is active on its own path and on every nested path (lists, forms and detail pages). */
export function isActiveSection(itemPath: string, pathname: string): boolean {
  if (itemPath === '/') return pathname === '/'
  return pathname === itemPath || pathname.startsWith(itemPath + '/')
}
