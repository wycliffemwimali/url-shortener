import { afterEach, describe, expect, it, vi } from 'vitest'
import { request, ApiError } from '../src/services/http'
afterEach(() => vi.unstubAllGlobals())
describe('API client', () => {
  it('surfaces the backend problem detail and status', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify({ detail: 'This key was already used.' }), { status: 409 })))
    await expect(request('/links')).rejects.toMatchObject({ message: 'This key was already used.', status: 409 })
  })
  it('handles non-JSON failures without exposing HTML', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>Proxy failure</html>', { status: 502 })))
    await expect(request('/links')).rejects.toBeInstanceOf(ApiError)
  })
  it('passes the abort signal and bypasses HTTP caches', async () => {
    const controller = new AbortController()
    const fetch = vi.fn().mockResolvedValue(new Response('{}'))
    vi.stubGlobal('fetch', fetch)
    await request('/links', { signal: controller.signal })
    expect(fetch).toHaveBeenCalledWith('/api/v1/links', { signal: controller.signal, cache: 'no-store' })
  })
})
