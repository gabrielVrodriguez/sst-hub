import type { ReactNode } from 'react'

import { SidebarInset, SidebarProvider, SidebarTrigger } from '@/components/ui/sidebar'
import { DemoBanner } from '@/demo/DemoBanner'
import { ScrollToTop } from './ScrollToTop'
import { AppSidebar } from './AppSidebar'
import { BrandMark, Wordmark } from './BrandMark'

/**
 * Persistent application shell: side navigation (icon rail when collapsed, a drawer below 768px)
 * and the page content. There is no top bar on desktop; phones get a minimal one to open the drawer.
 */
export function AppShell({ children }: { children: ReactNode }) {
  return (
    <SidebarProvider>
      <AppSidebar />
      <SidebarInset>
        <header className="sticky top-0 z-10 flex h-12 shrink-0 items-center gap-2 border-b bg-card px-3 md:hidden">
          <SidebarTrigger aria-label="Abrir a navegação" />
          <BrandMark className="h-7 w-6" />
          <Wordmark className="text-base" />
        </header>
        <DemoBanner />
        <main className="flex-1 px-4 py-5 md:px-6">{children}</main>
        <ScrollToTop />
      </SidebarInset>
    </SidebarProvider>
  )
}
