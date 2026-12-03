import { useCallback, useEffect, useState } from 'react'
import { AlertTriangle, RefreshCw } from 'lucide-react'

import { fetchHealth, type HealthResponse } from '@/api/health'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { StatusBadge } from '@/components/status/StatusBadge'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { dependencyLabel } from './dependencyLabels'

type LoadState =
  | { kind: 'loading' }
  | { kind: 'loaded'; health: HealthResponse; checkedAt: Date }
  | { kind: 'error'; message: string }

export function SystemStatusPage() {
  const [state, setState] = useState<LoadState>({ kind: 'loading' })

  const load = useCallback(async (signal?: AbortSignal) => {
    setState({ kind: 'loading' })
    try {
      const health = await fetchHealth(signal)
      setState({ kind: 'loaded', health, checkedAt: new Date() })
    } catch (error) {
      if (signal?.aborted) return
      setState({ kind: 'error', message: error instanceof Error ? error.message : 'Erro inesperado.' })
    }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    void load(controller.signal)
    return () => controller.abort()
  }, [load])

  return (
    <>
      <PageHeader
        title="Status do sistema"
        description="Disponibilidade do backend e das integrações das quais ele depende."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Status do sistema' }]}
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()} disabled={state.kind === 'loading'}>
            <RefreshCw aria-hidden="true" />
            Atualizar
          </Button>
        }
      />
      <StatusContent state={state} onRetry={() => void load()} />
    </>
  )
}

function StatusContent({ state, onRetry }: { state: LoadState; onRetry: () => void }) {
  if (state.kind === 'loading') {
    return (
      <div role="status" aria-label="Verificando o status do sistema" className="space-y-3">
        <Skeleton className="h-20 w-full" />
        <Skeleton className="h-32 w-full" />
      </div>
    )
  }

  if (state.kind === 'error') {
    return (
      <Alert variant="destructive">
        <AlertTriangle aria-hidden="true" />
        <AlertTitle>Não foi possível consultar o backend</AlertTitle>
        <AlertDescription>
          <p>{state.message} Verifique se o servidor de aplicação está em execução.</p>
          <Button variant="outline" size="sm" className="mt-2" onClick={onRetry}>
            Tentar novamente
          </Button>
        </AlertDescription>
      </Alert>
    )
  }

  const { health, checkedAt } = state
  const dependencies = Object.entries(health.dependencies)

  return (
    <div className="space-y-4">
      <SectionPanel
        title="Status geral"
        description={`Última verificação às ${checkedAt.toLocaleTimeString('pt-BR')}`}
        actions={<StatusBadge status={health.status} />}
      >
        <p className="text-sm text-muted-foreground">
          {health.status === 'UP'
            ? 'Todas as dependências estão respondendo.'
            : 'Uma ou mais dependências estão indisponíveis. Os fluxos que dependem delas podem falhar.'}
        </p>
      </SectionPanel>

      <SectionPanel title="Dependências" description="Cada verificação tem tempo limite de 3 segundos.">
        <ul className="divide-y rounded-md border">
          {dependencies.map(([key, dependency]) => {
            const label = dependencyLabel(key)
            return (
              <li key={key} className="flex flex-col gap-1 px-3 py-2.5 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p className="text-sm font-medium">{label.name}</p>
                  {label.description && <p className="text-xs text-muted-foreground">{label.description}</p>}
                  {dependency.detail && <p className="mt-1 text-xs text-destructive">{dependency.detail}</p>}
                </div>
                <StatusBadge status={dependency.status} />
              </li>
            )
          })}
        </ul>
      </SectionPanel>
    </div>
  )
}
