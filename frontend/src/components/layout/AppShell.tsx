import type { ReactNode } from 'react'

import { Separator } from '@/components/ui/separator'
import { SidebarInset, SidebarProvider, SidebarTrigger } from '@/components/ui/sidebar'
import { AppSidebar } from './AppSidebar'

/**
 * Persistent application shell: side navigation (collapsed into a drawer below 768px),
 * a compact top bar and the page content area.
 */
export function AppShell({ children }: { children: ReactNode }) {
  return (
    <SidebarProvider>
      <AppSidebar />
      <SidebarInset>
        <header className="sticky top-0 z-10 flex h-12 shrink-0 items-center gap-2 border-b bg-card px-4">
          <SidebarTrigger aria-label="Abrir ou fechar a navegação" className="-ml-1" />
          <Separator orientation="vertical" className="mr-1 data-[orientation=vertical]:h-4" />
          <span className="text-sm font-medium">SST Hub</span>
          <span className="ml-auto hidden rounded-sm border border-dashed px-2 py-0.5 text-xs text-muted-foreground sm:inline">
            Ambiente local · dados sintéticos
          </span>
        </header>
        <main className="flex-1 px-4 py-5 md:px-6">{children}</main>
      </SidebarInset>
    </SidebarProvider>
  )
}
