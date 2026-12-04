/** Demo mode flag, kept in the browser: the console then shows synthetic, read-only data. */
export const DEMO_STORAGE_KEY = 'sst-hub.demo'

export function isDemoActive(): boolean {
  try {
    return window.localStorage.getItem(DEMO_STORAGE_KEY) === 'on'
  } catch {
    return false
  }
}

export function setDemoActive(active: boolean) {
  try {
    if (active) window.localStorage.setItem(DEMO_STORAGE_KEY, 'on')
    else window.localStorage.removeItem(DEMO_STORAGE_KEY)
  } catch {
    // Without storage the mode cannot be kept; the console stays in real mode.
  }
}
