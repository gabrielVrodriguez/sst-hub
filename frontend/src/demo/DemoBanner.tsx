import { FlaskConical, LogOut } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useDemoMode } from './demo-context'

/** Always-visible notice while the console shows demo data, with a one-click way out. */
export function DemoBanner() {
  const { active, exit } = useDemoMode()
  if (!active) return null
  return (
    <div role="status" aria-label="Modo demonstração ativo"
      className="sticky top-12 z-10 flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-warning/40 bg-warning/15 px-4 py-2 text-sm md:top-0 md:px-6">
      <FlaskConical aria-hidden="true" className="size-4 shrink-0 text-warning" />
      <p className="min-w-0 flex-1">
        <strong className="font-semibold">Modo demonstração</strong>
        <span className="text-muted-foreground sm:hidden"> · somente leitura</span>
        <span className="hidden text-muted-foreground sm:inline"> · dados fictícios, somente leitura. Nada é gravado.</span>
      </p>
      <Button size="sm" variant="outline" onClick={exit} className="bg-card" aria-label="Sair da demonstração">
        <LogOut aria-hidden="true" />
        <span className="sm:hidden">Sair</span>
        <span className="hidden sm:inline">Sair da demonstração</span>
      </Button>
    </div>
  )
}
