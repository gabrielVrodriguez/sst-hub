/** Typed client for GET /sst-hub-backend/api/health. */

export type HealthStatus = 'UP' | 'DOWN'

export interface DependencyHealth {
  status: HealthStatus
  /** Short error summary, present only when the dependency is down. */
  detail?: string
}

export interface HealthResponse {
  status: HealthStatus
  dependencies: Record<string, DependencyHealth>
}

export const HEALTH_URL = '/sst-hub-backend/api/health'

/** Raised when the backend cannot be reached or answers with something other than a health report. */
export class BackendUnavailableError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'BackendUnavailableError'
  }
}

/**
 * Fetches the health report. HTTP 503 is a valid answer (a dependency is down) and still
 * carries the report; any other failure means the backend itself is unavailable.
 */
export async function fetchHealth(signal?: AbortSignal): Promise<HealthResponse> {
  let response: Response
  try {
    response = await fetch(HEALTH_URL, { headers: { Accept: 'application/json' }, signal })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new BackendUnavailableError('O backend não respondeu.')
  }

  if (response.status !== 200 && response.status !== 503) {
    throw new BackendUnavailableError(`O backend respondeu com HTTP ${response.status}.`)
  }

  try {
    return (await response.json()) as HealthResponse
  } catch {
    throw new BackendUnavailableError('O backend retornou uma resposta inválida.')
  }
}
