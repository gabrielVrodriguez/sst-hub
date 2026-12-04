import { useQuery, useQueryClient } from '@tanstack/react-query'
import { RotateCcw, X } from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'

import { ApiError } from '@/api/client'
import { outboxApi, type OutboxEvent } from '@/api/outbox'
import { DataTable } from '@/components/data/DataTable'
import { PaginationBar } from '@/components/data/PaginationBar'
import { ActionDialog } from '@/components/feedback/ActionDialog'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { NativeSelect } from '@/components/form/NativeSelect'
import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { EventStatusBadge } from '@/components/status/EventStatusBadge'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import {
  EVENT_TYPE_LABELS, OUTBOX_STATUSES, OUTBOX_STATUS_LABELS, TARGET_MODES, TARGET_MODE_HINTS, TARGET_MODE_LABELS,
  type OutboxEventStatus, type TargetMode,
} from './labels'

const PAGE_SIZE = 20
const REFRESH_MS = 3000
const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' })
const formatInstant = (iso?: string) => (iso ? dateTime.format(new Date(iso)) : '—')

export function IntegrationPage() {
  const [params, setParams] = useSearchParams()
  const status = (params.get('status') ?? undefined) as OutboxEventStatus | undefined
  const page = Number(params.get('pagina') ?? '0') || 0
  const [retrying, setRetrying] = useState<OutboxEvent>()
  const queryClient = useQueryClient()

  const events = useQuery({
    queryKey: ['outbox', 'events', { status, page }],
    queryFn: ({ signal }) => outboxApi.search({ status, page, size: PAGE_SIZE }, signal),
    refetchInterval: REFRESH_MS,
  })
  const summary = useQuery({ queryKey: ['outbox', 'summary'], queryFn: ({ signal }) => outboxApi.summary(signal), refetchInterval: REFRESH_MS })

  const filter = (next?: OutboxEventStatus) => setParams(next ? { status: next } : {})

  const retry = async () => {
    if (!retrying) return
    try {
      await outboxApi.retry(retrying.eventId)
      toast.success('Evento reenfileirado para nova entrega.')
    } finally {
      await queryClient.invalidateQueries({ queryKey: ['outbox'] })
    }
  }

  return (
    <>
      <PageHeader
        title="Integração"
        description="Eventos do Outbox entregues ao S-2220 simulado. A página se atualiza a cada 3 segundos."
        breadcrumbs={[{ label: 'Início', to: '/' }, { label: 'Integração' }]}
      />
      <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
        <SectionPanel title="Eventos por status">
          <ul className="grid grid-cols-2 gap-2 sm:grid-cols-4" aria-label="Eventos por status">
            {OUTBOX_STATUSES.map((value) => (
              <li key={value}>
                <button type="button" onClick={() => filter(status === value ? undefined : value)} aria-pressed={status === value}
                  className="flex w-full flex-col items-start gap-1.5 rounded-md border p-3 text-left transition-colors hover:bg-accent aria-pressed:border-primary aria-pressed:bg-accent">
                  <EventStatusBadge status={value} />
                  <span className="text-2xl font-semibold tabular-nums" aria-label={`${summary.data?.[value] ?? 0} ${OUTBOX_STATUS_LABELS[value]}`}>
                    {summary.data ? summary.data[value] : '—'}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </SectionPanel>
        <TargetPanel />
      </div>

      <div className="mt-6 mb-3 flex flex-wrap items-center gap-2">
        <NativeSelect aria-label="Filtrar por status" className="w-full sm:w-56" value={status ?? ''}
          onChange={(event) => filter((event.target.value || undefined) as OutboxEventStatus | undefined)}>
          <option value="">Todos os status</option>
          {OUTBOX_STATUSES.map((value) => <option key={value} value={value}>{OUTBOX_STATUS_LABELS[value]}</option>)}
        </NativeSelect>
        {status && (
          <Button variant="ghost" size="sm" onClick={() => filter(undefined)}><X aria-hidden="true" />Limpar filtro</Button>
        )}
      </div>
      {events.isPending && <div role="status" aria-label="Carregando eventos" className="space-y-2"><Skeleton className="h-10 w-full" /><Skeleton className="h-10 w-full" /></div>}
      {events.isError && <ErrorState title="Não foi possível carregar os eventos" message={events.error.message} onRetry={() => void events.refetch()} />}
      {events.data && events.data.items.length === 0 && (
        <EmptyState title={status ? 'Nenhum evento com este status' : 'Nenhum evento registrado'}
          description={status ? undefined : 'Os eventos são registrados quando um ASO é emitido.'} />
      )}
      {events.data && events.data.items.length > 0 && (
        <>
          <DataTable<OutboxEvent>
            caption="Eventos de integração"
            rows={events.data.items}
            rowKey={(event) => event.eventId}
            columns={[
              { header: 'Registrado em', cell: (event) => <span className="tabular-nums">{formatInstant(event.createdAt)}</span>, className: 'w-40' },
              { header: 'Evento', cell: (event) => <EventName event={event} /> },
              { header: 'Status', cell: (event) => <EventStatusBadge status={event.status} />, className: 'w-36' },
              { header: 'Tentativas', cell: (event) => <span className="tabular-nums">{event.attempts}</span>, className: 'w-24' },
              { header: 'Situação', cell: (event) => <EventSituation event={event} /> },
              {
                header: 'Ações',
                cell: (event) => event.status === 'FAILED' && (
                  <Button size="sm" variant="outline" onClick={() => setRetrying(event)}><RotateCcw aria-hidden="true" />Reprocessar</Button>
                ),
                className: 'w-32',
              },
            ]}
            renderCard={(event) => (
              <div className="space-y-1.5">
                <span className="flex items-center justify-between gap-2">
                  <EventName event={event} />
                  <EventStatusBadge status={event.status} />
                </span>
                <span className="block text-sm text-muted-foreground tabular-nums">
                  {formatInstant(event.createdAt)} · {event.attempts} {event.attempts === 1 ? 'tentativa' : 'tentativas'}
                </span>
                <EventSituation event={event} />
                {event.status === 'FAILED' && (
                  <Button size="sm" variant="outline" onClick={() => setRetrying(event)}><RotateCcw aria-hidden="true" />Reprocessar</Button>
                )}
              </div>
            )}
          />
          <PaginationBar {...events.data} onPageChange={(next) => setParams({ ...(status ? { status } : {}), pagina: String(next) })} />
        </>
      )}
      <ActionDialog open={!!retrying} onOpenChange={(open) => !open && setRetrying(undefined)}
        title="Reprocessar evento" confirmLabel="Reprocessar"
        description="O evento volta para a fila com um novo limite de 5 tentativas. O destino ignora entregas repetidas do mesmo evento."
        onConfirm={retry} />
    </>
  )
}

function EventName({ event }: { event: OutboxEvent }) {
  return (
    <span className="min-w-0">
      <span className="block font-medium">{EVENT_TYPE_LABELS[event.eventType] ?? event.eventType}</span>
      {event.aggregateType === 'ASO'
        ? <Link to={`/asos/${event.aggregateId}`} className="text-sm text-primary hover:underline">ASO nº {event.aggregateId}</Link>
        : <span className="text-sm text-muted-foreground">{event.aggregateType} {event.aggregateId}</span>}
    </span>
  )
}

/** What happens next (or happened) to the event, in words. */
function EventSituation({ event }: { event: OutboxEvent }) {
  return (
    <span className="block text-sm">
      {event.status === 'PROCESSED' && <>Entregue em <span className="tabular-nums">{formatInstant(event.processedAt)}</span></>}
      {event.status === 'PENDING' && (event.attempts > 0
        ? <>Nova tentativa às <span className="tabular-nums">{formatInstant(event.nextAttemptAt)}</span></>
        : 'Aguardando a primeira entrega')}
      {event.status === 'PROCESSING' && 'Em entrega'}
      {event.status === 'FAILED' && 'Tentativas esgotadas'}
      {event.lastError && event.status !== 'PROCESSED' && <span className="mt-0.5 block break-words text-muted-foreground">{event.lastError}</span>}
    </span>
  )
}

function TargetPanel() {
  const queryClient = useQueryClient()
  const target = useQuery({ queryKey: ['outbox', 'target'], queryFn: ({ signal }) => outboxApi.target(signal), refetchInterval: REFRESH_MS })
  const [saving, setSaving] = useState(false)

  const change = async (mode: TargetMode) => {
    setSaving(true)
    try {
      queryClient.setQueryData(['outbox', 'target'], await outboxApi.changeTarget(mode))
      toast.success(`Destino em modo "${TARGET_MODE_LABELS[mode]}".`)
    } catch (error) {
      toast.error(error instanceof ApiError ? error.message : 'Não foi possível alterar o modo.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SectionPanel title="Destino simulado (S-2220)" description="Receptor idempotente: aplica cada evento uma única vez, pelo identificador.">
      {target.isError && <p className="text-sm text-destructive">Não foi possível carregar o destino.</p>}
      {target.data && (
        <div className="space-y-3 text-sm">
          <div className="space-y-1.5">
            <Label htmlFor="targetMode">Modo de simulação</Label>
            <NativeSelect id="targetMode" value={target.data.mode} disabled={saving} aria-describedby="targetModeHint"
              onChange={(event) => void change(event.target.value as TargetMode)}>
              {TARGET_MODES.map((mode) => <option key={mode} value={mode}>{TARGET_MODE_LABELS[mode]}</option>)}
            </NativeSelect>
            <p id="targetModeHint" className="text-muted-foreground">{TARGET_MODE_HINTS[target.data.mode]}</p>
          </div>
          <dl className="grid grid-cols-2 gap-3">
            <div>
              <dt className="text-xs font-medium tracking-wide text-muted-foreground uppercase">Eventos recebidos</dt>
              <dd className="text-xl font-semibold tabular-nums">{target.data.received}</dd>
            </div>
            <div>
              <dt className="text-xs font-medium tracking-wide text-muted-foreground uppercase">Duplicatas ignoradas</dt>
              <dd className="text-xl font-semibold tabular-nums">{target.data.duplicatesIgnored}</dd>
            </div>
          </dl>
        </div>
      )}
    </SectionPanel>
  )
}
