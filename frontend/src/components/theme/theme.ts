/** Theme preference: follow the operating system, or force light or dark. */
export type ThemePreference = 'system' | 'light' | 'dark'
export type ResolvedTheme = 'light' | 'dark'

export const THEME_STORAGE_KEY = 'sst-hub.theme'

export const THEME_LABELS: Record<ThemePreference, string> = {
  system: 'Seguir o sistema',
  light: 'Claro',
  dark: 'Escuro',
}

/** Reads the stored preference; storage can be unavailable (private mode, blocked site data). */
export function readThemePreference(): ThemePreference {
  try {
    const stored = window.localStorage.getItem(THEME_STORAGE_KEY)
    return stored === 'light' || stored === 'dark' || stored === 'system' ? stored : 'system'
  } catch {
    return 'system'
  }
}

export function storeThemePreference(preference: ThemePreference) {
  try {
    window.localStorage.setItem(THEME_STORAGE_KEY, preference)
  } catch {
    // The preference then lasts for this page only.
  }
}

export function systemTheme(): ResolvedTheme {
  return typeof window.matchMedia === 'function' && window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}
