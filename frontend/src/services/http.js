const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1').replace(/\/+$/, '')
const DEFAULT_TIMEOUT_MS = 15000

export class ApiError extends Error {
  constructor(message, status = 0, fieldErrors = {}, correlationId = '') {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
    this.correlationId = correlationId
  }
}

export async function request(path, { signal, timeoutMs = DEFAULT_TIMEOUT_MS, ...options } = {}) {
  const controller = new AbortController()
  const cancel = () => controller.abort(signal.reason)
  if (signal?.aborted) cancel()
  else signal?.addEventListener('abort', cancel, { once: true })
  const timer = setTimeout(() => controller.abort(new DOMException('Request timed out', 'TimeoutError')), timeoutMs)
  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...options, signal: controller.signal, cache: 'no-store', credentials: 'omit',
    })
    let body
    try { body = await response.json() }
    catch (error) { if (controller.signal.aborted) throw error }
    const correlationId = body?.correlationId || response.headers.get('X-Correlation-ID') || ''
    if (!response.ok) {
      const fallback = response.status === 503 ? 'Storage is temporarily unavailable. Please retry.' : `Request failed (${response.status}). Please try again.`
      throw new ApiError(body?.detail || fallback, response.status, body?.fieldErrors || {}, correlationId)
    }
    if (!body) throw new ApiError('The server returned an unexpected response. Please try again.', response.status, {}, correlationId)
    return body
  } catch (error) {
    if (signal?.aborted) throw new DOMException('Request cancelled', 'AbortError')
    if (controller.signal.reason?.name === 'TimeoutError') throw new ApiError('The request timed out. Retry to safely check whether your link was created.')
    if (error instanceof ApiError) throw error
    throw new ApiError('Cannot reach the server. Check your connection and try again.')
  } finally {
    clearTimeout(timer)
    signal?.removeEventListener('abort', cancel)
  }
}
