/** Typed HTTP client for the SST Hub API, turning the shared error body into ApiError. */

export const API_BASE = '/sst-hub-backend/api'

export { ApiError, type FieldError } from './errors'
import { ApiError, type ErrorBody } from './errors'
import { demoRequest } from '@/demo/demo-api'
import { isDemoActive } from '@/demo/demo-mode'

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export async function apiRequest<T>(path: string, init: { method?: string; body?: unknown; signal?: AbortSignal } = {}): Promise<T> {
  // Demo mode answers from synthetic in-browser data and never calls the backend.
  if (isDemoActive()) return demoRequest<T>(init.method ?? 'GET', path)
  let response: Response
  try {
    response = await fetch(API_BASE + path, {
      method: init.method ?? 'GET',
      headers: { Accept: 'application/json', ...(init.body !== undefined ? { 'Content-Type': 'application/json; charset=utf-8' } : {}) },
      body: init.body !== undefined ? JSON.stringify(init.body) : undefined,
      signal: init.signal,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError(0, 'NETWORK_ERROR', 'O backend não respondeu. Verifique se o servidor está em execução.')
  }

  if (response.ok) {
    return (await response.json()) as T
  }

  let body: ErrorBody = {}
  try {
    body = (await response.json()) as ErrorBody
  } catch {
    // non-JSON error (e.g. proxy failure): fall back to a generic message
  }
  throw new ApiError(
    response.status,
    body.code ?? `HTTP_${response.status}`,
    body.message ?? `O servidor respondeu com HTTP ${response.status}.`,
    body.fieldErrors ?? [],
  )
}

/** Query string from defined, non-empty values. */
export function queryString(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
  }
  const text = search.toString()
  return text ? `?${text}` : ''
}
