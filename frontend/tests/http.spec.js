import { afterEach, describe, expect, it, vi } from 'vitest'
import { request, ApiError } from '../src/services/http'
afterEach(() => { vi.unstubAllGlobals(); vi.useRealTimers() })
describe('API client', () => {
  it('surfaces backend field errors, status and correlation ID', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify({ detail: 'Check the highlighted fields.', fieldErrors: { originalUrl: 'URL is required.' }, correlationId: 'request-123' }), { status: 400 })))
    await expect(request('/links')).rejects.toMatchObject({ status: 400, fieldErrors: { originalUrl: 'URL is required.' }, correlationId: 'request-123' })
  })
  it('handles non-JSON failures without exposing HTML', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>Proxy failure</html>', { status: 502 })))
    await expect(request('/links')).rejects.toBeInstanceOf(ApiError)
  })
  it('uses the direct API origin and bypasses caches and credentials', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('{}'))
    vi.stubGlobal('fetch', fetch)
    await request('/links')
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/v1/links', expect.objectContaining({ signal: expect.any(AbortSignal), cache: 'no-store', credentials: 'omit' }))
  })
  it('forwards caller cancellation', async () => {
    vi.stubGlobal('fetch', vi.fn((_url, { signal }) => new Promise((_resolve, reject) => signal.addEventListener('abort', () => reject(signal.reason)))))
    const controller = new AbortController()
    const pending = request('/links', { signal: controller.signal })
    controller.abort()
    await expect(pending).rejects.toMatchObject({ name: 'AbortError' })
  })
  it('times out without automatically retrying a mutation', async () => {
    vi.useFakeTimers()
    const fetch = vi.fn((_url, { signal }) => new Promise((_resolve, reject) => signal.addEventListener('abort', () => reject(signal.reason))))
    vi.stubGlobal('fetch', fetch)
    const assertion = expect(request('/links', { method: 'POST', timeoutMs: 100 })).rejects.toMatchObject({ message: expect.stringContaining('timed out') })
    await vi.advanceTimersByTimeAsync(100)
    await assertion
    expect(fetch).toHaveBeenCalledTimes(1)
  })
})
