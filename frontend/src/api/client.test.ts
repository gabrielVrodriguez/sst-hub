import { ApiError, apiRequest, queryString } from './client'

function jsonResponse(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

describe('apiRequest', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => vi.unstubAllGlobals())

  it('returns the parsed body on success and sends JSON', async () => {
    fetchMock.mockResolvedValue(jsonResponse(201, { id: 1 }))

    const result = await apiRequest<{ id: number }>('/companies', { method: 'POST', body: { legalName: 'X' } })

    expect(result).toEqual({ id: 1 })
    expect(fetchMock).toHaveBeenCalledWith(
      '/sst-hub-backend/api/companies',
      expect.objectContaining({ method: 'POST', body: '{"legalName":"X"}' }),
    )
  })

  it('turns the shared error body into an ApiError with field errors', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(409, { code: 'CONFLICT', message: 'Já existe.', fieldErrors: [{ field: 'cnpj', message: 'Já existe uma empresa com este CNPJ.' }] }),
    )

    const error = await apiRequest('/companies', { method: 'POST', body: {} }).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).status).toBe(409)
    expect((error as ApiError).code).toBe('CONFLICT')
    expect((error as ApiError).messageFor('cnpj')).toBe('Já existe uma empresa com este CNPJ.')
  })

  it('reports a network failure as NETWORK_ERROR', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    const error = await apiRequest('/companies').catch((e: unknown) => e)

    expect((error as ApiError).code).toBe('NETWORK_ERROR')
  })

  it('handles non-JSON error responses', async () => {
    fetchMock.mockResolvedValue(new Response('Bad Gateway', { status: 502 }))

    const error = await apiRequest('/companies').catch((e: unknown) => e)

    expect((error as ApiError).code).toBe('HTTP_502')
  })
})

describe('queryString', () => {
  it('skips empty values', () => {
    expect(queryString({ q: '', page: 0, size: 20, companyId: undefined })).toBe('?page=0&size=20')
    expect(queryString({})).toBe('')
  })
})
