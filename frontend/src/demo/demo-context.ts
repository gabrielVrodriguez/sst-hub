import { createContext, useContext } from 'react'

import { isDemoActive } from './demo-mode'

export interface DemoModeValue {
  active: boolean
  enter: () => void
  exit: () => void
}

export const DemoModeContext = createContext<DemoModeValue | undefined>(undefined)

/** Demo mode state; outside the provider (isolated tests) it reports the stored flag and does nothing. */
export function useDemoMode(): DemoModeValue {
  return useContext(DemoModeContext) ?? { active: isDemoActive(), enter: () => {}, exit: () => {} }
}
