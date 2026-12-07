import { useQueryClient } from '@tanstack/react-query'
import { useMemo, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'

import { resetDemoData } from './demo-api'
import { DemoModeContext, type DemoModeValue } from './demo-context'
import { isDemoActive, setDemoActive } from './demo-mode'

/**
 * Switches the console between real data and the synthetic demo. Every switch clears the
 * query cache, so no screen ever mixes real and demo data, and returns to the overview.
 */
export function DemoModeProvider({ children }: { children: ReactNode }) {
  const [active, setActive] = useState(isDemoActive)
  const queryClient = useQueryClient()
  const navigate = useNavigate()

  const value = useMemo<DemoModeValue>(() => {
    const switchTo = (next: boolean) => {
      setDemoActive(next)
      if (next) resetDemoData()
      setActive(next)
      queryClient.clear()
      navigate('/')
      toast.success(next ? 'Modo demonstração ativado: dados fictícios, somente leitura.' : 'Você saiu da demonstração e voltou aos dados reais.')
    }
    return { active, enter: () => switchTo(true), exit: () => switchTo(false) }
  }, [active, queryClient, navigate])

  return <DemoModeContext.Provider value={value}>{children}</DemoModeContext.Provider>
}
