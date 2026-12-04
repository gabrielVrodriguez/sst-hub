import { useContext } from 'react'

import { ThemeContext } from './theme-context'
import type { ResolvedTheme } from './theme'

/** The resolved theme, or light outside a ThemeProvider (e.g. isolated component tests). */
export function useOptionalTheme(): ResolvedTheme {
  return useContext(ThemeContext)?.resolved ?? 'light'
}
