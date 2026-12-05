import type { MouseEvent } from 'react'
import { NavLink, useLocation } from 'react-router-dom'

import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarRail,
  useSidebar,
} from '@/components/ui/sidebar'
import { Wordmark } from './BrandMark'
import { isActiveSection, navigationItems } from './navigation'
import { SidebarBrandToggle } from './SidebarBrandToggle'
import { DemoMenuItem } from './DemoMenuItem'
import { ThemeMenu } from './ThemeMenu'

const INTERACTIVE = 'a, button, input, select, textarea, [role="menuitem"], [role="menu"]'

export function AppSidebar() {
  const { pathname } = useLocation()
  const { state, setOpen, isMobile } = useSidebar()
  const collapsed = state === 'collapsed' && !isMobile

  /** A click on an empty part of the collapsed sidebar expands it. */
  const expandOnEmptyClick = (event: MouseEvent<HTMLDivElement>) => {
    if (collapsed && !(event.target as HTMLElement).closest(INTERACTIVE)) setOpen(true)
  }

  return (
    <Sidebar collapsible="icon" aria-label="Navegação principal" onClick={expandOnEmptyClick}
      className={collapsed ? '[&_[data-sidebar=sidebar]]:cursor-e-resize' : undefined}>
      <SidebarHeader>
        <div className="flex items-center gap-2 px-1 py-1.5 group-data-[collapsible=icon]:px-0">
          <SidebarBrandToggle />
          <div className="grid leading-tight group-data-[collapsible=icon]:hidden">
            <Wordmark className="text-base" />
            <span className="text-xs text-muted-foreground">Saúde e segurança do trabalho</span>
          </div>
        </div>
      </SidebarHeader>
      <SidebarContent>
        <SidebarGroup>
          <SidebarGroupLabel>Operação</SidebarGroupLabel>
          <SidebarGroupContent>
            <SidebarMenu>
              {navigationItems.map((item) => (
                <SidebarMenuItem key={item.to}>
                  <SidebarMenuButton asChild isActive={isActiveSection(item.to, pathname)} tooltip={item.label} className="cursor-pointer">
                    <NavLink to={item.to} end={item.to === '/'}>
                      <item.icon aria-hidden="true" />
                      <span>{item.label}</span>
                    </NavLink>
                  </SidebarMenuButton>
                </SidebarMenuItem>
              ))}
            </SidebarMenu>
          </SidebarGroupContent>
        </SidebarGroup>
      </SidebarContent>
      <SidebarFooter>
        <SidebarMenu>
          <SidebarMenuItem>
            <DemoMenuItem />
          </SidebarMenuItem>
          <SidebarMenuItem>
            <ThemeMenu />
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarFooter>
      <SidebarRail aria-label={collapsed ? 'Expandir navegação' : 'Recolher navegação'} title={collapsed ? 'Expandir navegação' : 'Recolher navegação'} />
    </Sidebar>
  )
}
