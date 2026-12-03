import { useState, type ReactNode } from 'react'

import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'

interface ActionDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  description?: string
  confirmLabel: string
  destructive?: boolean
  /** Return a message to keep the dialog open and show it (e.g. local validation). */
  onConfirm: () => Promise<string | void> | string | void
  children?: ReactNode
}

/** Confirmation for consequential actions, optionally with fields (date, reason). */
export function ActionDialog({ open, onOpenChange, title, description, confirmLabel, destructive, onConfirm, children }: ActionDialogProps) {
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string>()

  const confirm = async () => {
    setSubmitting(true)
    setError(undefined)
    try {
      const message = await onConfirm()
      if (message) setError(message)
      else onOpenChange(false)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Não foi possível concluir a ação.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        if (!next) setError(undefined)
        onOpenChange(next)
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          {description && <DialogDescription>{description}</DialogDescription>}
        </DialogHeader>
        {children}
        {error && (
          <Alert variant="destructive">
            <AlertDescription>{error}</AlertDescription>
          </Alert>
        )}
        <DialogFooter>
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)} disabled={submitting}>
            Voltar
          </Button>
          <Button type="button" variant={destructive ? 'destructive' : 'default'} onClick={() => void confirm()} disabled={submitting}>
            {submitting ? 'Aguarde…' : confirmLabel}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
