import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Ban, CalendarClock, ClipboardCheck, FileCheck2, FilePlus2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'

import { asosApi } from '@/api/asos'
import { ApiError } from '@/api/client'
import { examsApi, type Exam } from '@/api/exams'
import { ActionDialog } from '@/components/feedback/ActionDialog'
import { DatePicker } from '@/components/form/DatePicker'
import { ErrorState } from '@/components/feedback/ErrorState'
import { RecordChip, RecordHeader } from '@/components/layout/RecordHeader'
import { SectionNav, type SectionLink } from '@/components/layout/SectionNav'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { ExamStatusBadge } from '@/components/status/ExamStatusBadge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { Detail } from '@/features/companies/CompanyDetailPage'
import { formatDate, todayIso } from '@/lib/dates'
import { CONCLUSION_LABELS, EXAM_STATUS_LABELS, EXAM_TITLES, EXAM_TYPE_LABELS } from './labels'
import { ClinicRequests } from './ClinicRequests'
import { ExamHistory } from './ExamHistory'
import { ExamResultPanel } from './ExamResultPanel'

type DialogKind = 'performed' | 'reschedule' | 'cancel' | 'aso' | undefined

export function ExamDetailPage() {
  const id = Number(useParams().id)
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const query = useQuery({ queryKey: ['exam', id], queryFn: ({ signal }) => examsApi.get(id, signal) })
  const [dialog, setDialog] = useState<DialogKind>()
  const [newDate, setNewDate] = useState('')
  const [reason, setReason] = useState('')
  const [requesting, setRequesting] = useState(false)

  /** Runs an exam action; on a concurrent modification the exam is reloaded before the error is shown. */
  const run = async (action: (exam: Exam) => Promise<Exam>, success: string) => {
    const exam = query.data as Exam
    try {
      const updated = await action(exam)
      queryClient.setQueryData(['exam', id], updated)
      await queryClient.invalidateQueries({ queryKey: ['exams'] })
      toast.success(success)
    } catch (error) {
      if (error instanceof ApiError && (error.code === 'CONCURRENT_MODIFICATION' || error.code === 'INVALID_STATE_TRANSITION')) {
        await query.refetch()
      }
      throw error
    }
  }

  /**
   * Asks the clinic for the result. Every outcome becomes a toast; after a failure the exam is
   * reloaded so the logged attempt (and any concurrent change) shows up.
   */
  const requestResult = async () => {
    const current = query.data as Exam
    setRequesting(true)
    try {
      const answer = await examsApi.requestResult(current.id, current.version)
      queryClient.setQueryData(['exam', id], answer.exam)
      await queryClient.invalidateQueries({ queryKey: ['exams'] })
      if (answer.outcome === 'COMPLETED' && answer.exam.result) {
        toast.success(`Resultado recebido: ${CONCLUSION_LABELS[answer.exam.result.conclusion]}. Exame concluído.`)
      } else {
        toast.info('A clínica ainda não liberou o resultado. Tente novamente mais tarde.')
      }
    } catch (error) {
      toast.error(error instanceof ApiError ? error.messageFor('clinicReference') ?? error.message : 'Não foi possível consultar a clínica.')
      await query.refetch()
    } finally {
      setRequesting(false)
    }
  }

  /** Issues the ASO and opens it; a conflict (already issued meanwhile) reloads the exam to show the link. */
  const issueAso = async () => {
    const current = query.data as Exam
    try {
      const aso = await asosApi.issue(current.id)
      await queryClient.invalidateQueries({ queryKey: ['exam', id] })
      await queryClient.invalidateQueries({ queryKey: ['asos'] })
      toast.success('ASO emitido.')
      navigate(`/asos/${aso.id}`)
    } catch (error) {
      if (error instanceof ApiError && (error.code === 'CONFLICT' || error.code === 'INVALID_STATE_TRANSITION')) {
        await query.refetch()
      }
      throw error
    }
  }

  const exam = query.data
  const title = exam ? EXAM_TITLES[exam.examType] : 'Exame'

  return (
    <>
      <RecordHeader
        eyebrow={title}
        title={exam?.employeeName ?? 'Exame'}
        code={`#${id}`}
        backTo="/exames"
        backLabel="Voltar para exames"
        chips={exam && (
          <>
            <ExamStatusBadge status={exam.status} />
            <RecordChip label="Empresa">{exam.companyLegalName}</RecordChip>
            <RecordChip label="Data">{formatDate(exam.scheduledDate)}</RecordChip>
            {exam.clinicReference && <RecordChip label="Protocolo">{exam.clinicReference}</RecordChip>}
          </>
        )}
        actions={exam && <ExamActions exam={exam} onOpen={(kind) => { setNewDate(''); setReason(''); setDialog(kind) }} />}
      />
      {query.isPending && <Skeleton className="h-48 w-full" />}
      {query.isError && <ErrorState title="Não foi possível carregar o exame" message={query.error.message} onRetry={() => void query.refetch()} />}
      {exam && (
        <div className="grid items-start gap-6 xl:grid-cols-[11rem_minmax(0,1fr)]">
          <SectionNav sections={examSections(exam)} />
          <div className="max-w-5xl space-y-4">
            <SectionPanel id="dados" title="Dados do exame" actions={<ExamStatusBadge status={exam.status} />}>
              <dl className="grid gap-4 text-sm sm:grid-cols-2">
                <Detail label="Funcionário" value={<Link to={`/funcionarios/${exam.employeeId}`} className="text-primary hover:underline">{exam.employeeName}</Link>} />
                <Detail label="Empresa" value={<Link to={`/empresas/${exam.companyId}`} className="text-primary hover:underline">{exam.companyLegalName}</Link>} />
                <Detail label="Tipo" value={EXAM_TYPE_LABELS[exam.examType]} />
                <Detail label="Data do exame" value={formatDate(exam.scheduledDate)} />
                <Detail label="Status" value={EXAM_STATUS_LABELS[exam.status]} />
                {exam.cancellationReason && <Detail label="Motivo do cancelamento" value={exam.cancellationReason} />}
              </dl>
              <ClinicReference exam={exam} onSave={(reference) => run((current) => examsApi.assignClinicReference(current.id, current.version, reference), 'Protocolo atualizado.')} />
            </SectionPanel>
            {(exam.status === 'RESULT_PENDING' || exam.result) && (
              <SectionPanel id="resultado" title="Resultado">
                <ExamResultPanel exam={exam} requesting={requesting} onRequest={() => void requestResult()} />
              </SectionPanel>
            )}
            <SectionPanel id="historico" title="Histórico" description="Mudanças de status em ordem cronológica.">
              <ExamHistory history={exam.history} />
            </SectionPanel>
            {(exam.status === 'RESULT_PENDING' || exam.clinicRequests.length > 0) && (
              <SectionPanel id="consultas" title="Consultas à clínica" description="Últimas consultas, da mais recente para a mais antiga.">
                <ClinicRequests requests={exam.clinicRequests} />
              </SectionPanel>
            )}
          </div>
        </div>
      )}
      <ActionDialog open={dialog === 'performed'} onOpenChange={(open) => !open && setDialog(undefined)}
        title="Registrar realização" description="Confirma que o exame foi realizado na clínica? Ele passa a aguardar o resultado."
        confirmLabel="Registrar realização"
        onConfirm={() => run((current) => examsApi.markPerformed(current.id, current.version), 'Realização registrada.')} />
      <ActionDialog open={dialog === 'aso'} onOpenChange={(open) => !open && setDialog(undefined)}
        title="Emitir ASO" confirmLabel="Emitir ASO"
        description="O ASO registra a conclusão da clínica e os dados atuais do funcionário e da empresa. Depois de emitido, não pode ser alterado."
        onConfirm={issueAso} />
      <ActionDialog open={dialog === 'reschedule'} onOpenChange={(open) => !open && setDialog(undefined)}
        title="Reagendar exame" confirmLabel="Reagendar"
        onConfirm={() => newDate
          ? run((current) => examsApi.reschedule(current.id, current.version, newDate), 'Exame reagendado.')
          : 'Informe a nova data.'}>
        <div className="space-y-1.5">
          <Label htmlFor="newDate">Nova data</Label>
          <DatePicker id="newDate" value={newDate} onChange={setNewDate} min={todayIso()} />
        </div>
      </ActionDialog>
      <ActionDialog open={dialog === 'cancel'} onOpenChange={(open) => !open && setDialog(undefined)}
        title="Cancelar exame" description="O exame será encerrado. Esta ação não pode ser desfeita." confirmLabel="Cancelar exame" destructive
        onConfirm={() => reason.trim().length >= 3
          ? run((current) => examsApi.cancel(current.id, current.version, reason), 'Exame cancelado.')
          : 'Informe o motivo do cancelamento (mínimo de 3 caracteres).'}>
        <div className="space-y-1.5">
          <Label htmlFor="reason">Motivo do cancelamento</Label>
          <Textarea id="reason" rows={3} maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} />
        </div>
      </ActionDialog>
    </>
  )
}

/** Sections of the exam page, in reading order (for the side navigation). */
function examSections(exam: Exam): SectionLink[] {
  return [
    { id: 'dados', label: 'Dados do exame' },
    ...(exam.status === 'RESULT_PENDING' || exam.result ? [{ id: 'resultado', label: 'Resultado' }] : []),
    { id: 'historico', label: 'Histórico' },
    ...(exam.status === 'RESULT_PENDING' || exam.clinicRequests.length > 0 ? [{ id: 'consultas', label: 'Consultas à clínica' }] : []),
  ]
}

/** Only the actions valid for the current status are offered. */
function ExamActions({ exam, onOpen }: { exam: Exam; onOpen: (kind: DialogKind) => void }) {
  return (
    <div className="flex flex-wrap gap-2">
      {exam.status === 'SCHEDULED' && (
        <>
          <Button size="sm" onClick={() => onOpen('performed')}><ClipboardCheck aria-hidden="true" />Registrar realização</Button>
          <Button size="sm" variant="outline" onClick={() => onOpen('reschedule')}><CalendarClock aria-hidden="true" />Reagendar</Button>
        </>
      )}
      {exam.status === 'COMPLETED' && (exam.asoId
        ? (
          <Button asChild size="sm" variant="outline">
            <Link to={`/asos/${exam.asoId}`}><FileCheck2 aria-hidden="true" />Ver ASO</Link>
          </Button>
        )
        : <Button size="sm" onClick={() => onOpen('aso')}><FilePlus2 aria-hidden="true" />Emitir ASO</Button>)}
      {(exam.status === 'SCHEDULED' || exam.status === 'RESULT_PENDING') && (
        <Button size="sm" variant="outline" onClick={() => onOpen('cancel')}><Ban aria-hidden="true" />Cancelar</Button>
      )}
    </div>
  )
}

/** The clinic's protocol number: editable while the exam is open (scheduled or awaiting its result). */
function ClinicReference({ exam, onSave }: { exam: Exam; onSave: (reference: string) => Promise<void> }) {
  const [value, setValue] = useState(exam.clinicReference ?? '')
  const [error, setError] = useState<string>()
  const editable = exam.status === 'SCHEDULED' || exam.status === 'RESULT_PENDING'

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError(undefined)
    try {
      await onSave(value.trim())
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.messageFor('clinicReference') ?? caught.message : 'Não foi possível salvar.')
    }
  }

  if (!editable) {
    return (
      <dl className="mt-4 text-sm">
        <Detail label="Protocolo da clínica" value={exam.clinicReference ?? '—'} />
      </dl>
    )
  }
  return (
    <form onSubmit={(event) => void submit(event)} className="mt-4 space-y-1.5">
      <Label htmlFor="clinicReferenceEdit">Protocolo da clínica</Label>
      <div className="flex gap-2">
        <Input id="clinicReferenceEdit" className="max-w-56" maxLength={30} value={value} aria-invalid={!!error}
          onChange={(event) => setValue(event.target.value)} />
        <Button type="submit" size="sm" variant="outline" disabled={value.trim() === (exam.clinicReference ?? '')}>Salvar</Button>
      </div>
      {error && <p className="text-sm text-destructive">{error}</p>}
    </form>
  )
}
